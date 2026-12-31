package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.tags.BiomeTags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Small, condition-based passive abilities for the fourteen race identities and their branches. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RaceHeritageEvents {
    private RaceHeritageEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;

        var raceData = player.getPersistentData().getCompound("WorldsBeyondRaceEvolution");
        String raceId = raceData.getString("RaceId");
        RaceHeritageRules.Ability ability = RaceHeritageRules.abilityFor(raceId);
        if (ability == null) return;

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

    /** Matching choices accumulate their own talent tier; sibling gifts remain independent. */
    private static void applyBranchGifts(ServerPlayer player, net.minecraft.nbt.CompoundTag raceData, int phases) {
        int[] selections = new int[4];
        for (int phase = 1; phase <= phases; phase++) {
            String path = raceData.getString("Phase" + phase + "Path");
            if (path.length() != phase) continue;
            int branch = path.charAt(phase - 1) - '0';
            if (branch >= 1 && branch <= 3) selections[branch]++;
        }
        for (int branch = 1; branch <= 3; branch++) {
            int amplifier = RaceHeritageRules.branchGiftAmplifier(selections[branch]);
            if (amplifier < 0) continue;
            RaceHeritageRules.BranchGift gift = RaceHeritageRules.branchGiftFor(branch);
            switch (gift) {
                case MIGHT -> apply(player, MobEffects.DAMAGE_BOOST, amplifier);
                case BULWARK -> apply(player, MobEffects.DAMAGE_RESISTANCE, amplifier);
                case SWIFTNESS -> apply(player, MobEffects.MOVEMENT_SPEED, amplifier);
            }
        }
    }

    private static void apply(ServerPlayer player, MobEffect effect, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.getAmplifier() > amplifier) return;
        if (current != null && current.getAmplifier() == amplifier && current.getDuration() > 25) return;
        player.addEffect(new MobEffectInstance(effect, 45, amplifier, true, false, false));
    }
}
