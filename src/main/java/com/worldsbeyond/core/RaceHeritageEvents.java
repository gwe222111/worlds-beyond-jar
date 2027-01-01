package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.tags.BiomeTags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Temporarily dormant race passives; legacy implementation is retained for reactivation. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RaceHeritageEvents {
    private static final UUID MIGHT_GIFT_ID = UUID.fromString("6b8977a7-6ea4-4f4e-9f48-58f55a0c9d11");
    private static final UUID BULWARK_GIFT_ID = UUID.fromString("c1c88520-8c85-4be8-8ef6-5ad7f073f250");
    private static final UUID SWIFTNESS_GIFT_ID = UUID.fromString("9af8a8ca-2d72-4d96-b165-6a1e5c66fc23");

    private RaceHeritageEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;

        // Keep the legacy implementation below intact for reactivation, but do not execute it now.
        boolean racesEnabled = false;
        if (!racesEnabled) {
            clearBranchGifts(player);
            return;
        }

        var raceData = player.getPersistentData().getCompound("WorldsBeyondRaceEvolution");
        String raceId = raceData.getString("RaceId");
        RaceHeritageRules.Ability ability = RaceHeritageRules.abilityFor(raceId);
        if (ability == null) {
            clearBranchGifts(player);
            return;
        }

        int phases = RaceHeritageRules.unlockedPhases(RaceEvolutionProgress.chosenPhaseCount(player));
        int amplifier = RaceHeritageRules.amplifierForPhases(phases);
        BlockPos pos = player.blockPosition();
        boolean dark = player.level().getMaxLocalRawBrightness(pos) <= 7;

        switch (ability) {
            case ADAPTABILITY -> apply(player, MobEffects.LUCK, amplifier);
            case FOREST_AFFINITY -> {
                if (player.level().getBiome(pos).is(BiomeTags.IS_FOREST)) {
                    apply(player, MobEffects.MOVEMENT_SPEED, amplifier);
                }
            }
            case DEEP_FORGE -> {
                if (player.getY() < player.level().getSeaLevel() && dark) {
                    apply(player, MobEffects.DIG_SPEED, amplifier);
                    if (phases >= 3) apply(player, MobEffects.DAMAGE_RESISTANCE, 0);
                }
            }
            case BATTLE_FURY -> {
                if (player.getHealth() <= player.getMaxHealth() * 0.5F) {
                    apply(player, MobEffects.DAMAGE_BOOST, amplifier);
                }
            }
            case BEAST_INSTINCTS -> {
                apply(player, MobEffects.MOVEMENT_SPEED, amplifier);
                if (phases >= 2) apply(player, MobEffects.JUMP, Math.min(1, amplifier));
            }
            case DRAGON_BLOOD -> {
                apply(player, MobEffects.FIRE_RESISTANCE, 0);
                if (player.isOnFire() && phases >= 2) apply(player, MobEffects.DAMAGE_BOOST, 0);
            }
            case FAIRY_WINGS -> {
                if (!player.onGround() && !player.isInWater()) apply(player, MobEffects.SLOW_FALLING, 0);
                if (phases >= 2) apply(player, MobEffects.MOVEMENT_SPEED, Math.min(1, amplifier));
            }
            case DEATHLESS -> {
                if (dark) apply(player, MobEffects.DAMAGE_RESISTANCE, amplifier);
                if (dark && phases >= 2) apply(player, MobEffects.REGENERATION, 0);
            }
            case LIVING_CONSTRUCT -> {
                apply(player, MobEffects.DAMAGE_RESISTANCE, Math.min(1, amplifier));
                if (!player.isInWater() && phases >= 2) apply(player, MobEffects.DIG_SPEED, amplifier);
            }
            case TIDAL_BREATH -> {
                if (player.isInWater()) {
                    apply(player, MobEffects.WATER_BREATHING, 0);
                    apply(player, MobEffects.DOLPHINS_GRACE, amplifier);
                }
            }
            case SKY_BORN -> {
                if (!player.onGround() && !player.isInWater()) apply(player, MobEffects.SLOW_FALLING, 0);
                if (phases >= 2) apply(player, MobEffects.JUMP, Math.min(1, amplifier));
            }
            case GIANT_BLOOD -> {
                apply(player, MobEffects.DAMAGE_RESISTANCE, Math.min(1, amplifier));
                if (phases >= 2) apply(player, MobEffects.JUMP, 0);
            }
            case SHADOW_STEP -> {
                if (dark) {
                    apply(player, MobEffects.NIGHT_VISION, 0);
                    apply(player, MobEffects.MOVEMENT_SPEED, amplifier);
                }
            }
            case INFERNAL_HEART -> {
                apply(player, MobEffects.FIRE_RESISTANCE, 0);
                if (player.level().dimension() == Level.NETHER && phases >= 2) {
                    apply(player, MobEffects.DAMAGE_BOOST, amplifier);
                }
            }
        }
        applyBranchGifts(player, raceData, phases);
    }

    /** Remove branch gifts if the saved race is absent or not yet selected. */
    private static void clearBranchGifts(ServerPlayer player) {
        applyBranchBonus(player, Attributes.ATTACK_DAMAGE, MIGHT_GIFT_ID, "Worlds Beyond: Might", 0.0D);
        applyBranchBonus(player, Attributes.ARMOR, BULWARK_GIFT_ID, "Worlds Beyond: Bulwark", 0.0D);
        applyBranchBonus(player, Attributes.MOVEMENT_SPEED, SWIFTNESS_GIFT_ID, "Worlds Beyond: Swiftness", 0.0D);
    }

    /** Matching choices accumulate small attribute bonuses; all gifts remain independent. */
    private static void applyBranchGifts(ServerPlayer player, net.minecraft.nbt.CompoundTag raceData, int phases) {
        String[] paths = new String[4];
        for (int phase = 1; phase <= 4; phase++) {
            paths[phase - 1] = raceData.getString("Phase" + phase + "Path");
        }
        int[] selections = RaceHeritageRules.countBranchSelections(paths, phases);
        applyBranchBonus(player, Attributes.ATTACK_DAMAGE, MIGHT_GIFT_ID, "Worlds Beyond: Might",
            RaceHeritageRules.branchGiftBonus(RaceHeritageRules.BranchGift.MIGHT, selections[1]));
        applyBranchBonus(player, Attributes.ARMOR, BULWARK_GIFT_ID, "Worlds Beyond: Bulwark",
            RaceHeritageRules.branchGiftBonus(RaceHeritageRules.BranchGift.BULWARK, selections[2]));
        applyBranchBonus(player, Attributes.MOVEMENT_SPEED, SWIFTNESS_GIFT_ID, "Worlds Beyond: Swiftness",
            RaceHeritageRules.branchGiftBonus(RaceHeritageRules.BranchGift.SWIFTNESS, selections[3]));
    }

    /**
     * Keep an already-correct modifier untouched. This avoids marking the attribute dirty and
     * resending its value to clients every 20 ticks; a missing or stale modifier is self-healed.
     */
    private static void applyBranchBonus(ServerPlayer player, Attribute attribute, UUID id,
                                         String name, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;

        AttributeModifier existing = instance.getModifier(id);
        boolean operationChanged = existing != null
            && existing.getOperation() != AttributeModifier.Operation.ADDITION;
        boolean needsUpdate = RaceHeritageRules.branchGiftNeedsUpdate(
            existing != null, existing == null ? 0.0D : existing.getAmount(), amount);
        if (!needsUpdate && !operationChanged) return;

        if (existing != null) instance.removeModifier(id);
        if (amount > 0.0D) {
            instance.addTransientModifier(new AttributeModifier(
                id, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }

    private static void apply(ServerPlayer player, MobEffect effect, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.getAmplifier() > amplifier) return;
        if (current != null && current.getAmplifier() == amplifier && current.getDuration() > 25) return;
        // A short refresh window keeps conditional heritage effects from lingering after leaving
        // their biome, light level, dimension, water, or health condition.
        player.addEffect(new MobEffectInstance(effect, 25, amplifier, true, false, false));
    }
}
