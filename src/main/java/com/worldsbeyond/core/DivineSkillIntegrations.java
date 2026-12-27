package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Consumer;

/**
 * Optional cross-mod bridge. No hard link to either optional mod is kept in
 * bytecode, so servers without Epic Fight or Iron's Spells 'n Spellbooks still load normally.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineSkillIntegrations {
    private static final String COOLDOWN_KEY = "WorldsBeyondPatronAbilityCooldown";
    private static final String IRON_RESONANCE_KEY = "WorldsBeyondArcaneResonanceTick";
    private static boolean bootstrapped;

    private DivineSkillIntegrations() {}

    public static void bootstrap() {
        if (bootstrapped) return;
        bootstrapped = true;
        if (ModList.get().isLoaded("irons_spellbooks")) registerIronSpellListener();
        if (ModList.get().isLoaded("epicfight")) registerEpicFightListeners();
    }

    private static void registerIronSpellListener() {
        try {
            Class<?> eventType = Class.forName("io.redspace.ironsspellbooks.api.events.SpellOnCastEvent");
            Class<?> eventBusType = Class.forName("net.minecraftforge.eventbus.api.IEventBus");
            Method addListener = eventBusType.getMethod(
                "addListener", EventPriority.class, boolean.class, Class.class, Consumer.class);
            Consumer<Object> listener = DivineSkillIntegrations::onIronSpellCast;
            addListener.invoke(MinecraftForge.EVENT_BUS, EventPriority.NORMAL, false, eventType, listener);
            WorldsBeyond.LOGGER.info("Iron spell divine resonance bridge registered.");
        } catch (ReflectiveOperationException | LinkageError exception) {
            WorldsBeyond.LOGGER.warn("Iron spell cast bridge could not be registered; arcane skill nodes remain inactive.", exception);
        }
    }

    private static void registerEpicFightListeners() {
        try {
            Class<?> compat = Class.forName("com.worldsbeyond.core.EpicFightCompat");
            compat.getMethod("bootstrap").invoke(null);
            WorldsBeyond.LOGGER.info("Epic Fight divine combat bridge registered.");
        } catch (ReflectiveOperationException | LinkageError exception) {
            WorldsBeyond.LOGGER.warn("Epic Fight bridge could not be registered; Epic Fight bonuses remain inactive.", exception);
        }
    }

    private static void onIronSpellCast(Object event) {
        try {
            Object entity = event.getClass().getMethod("getPlayer").invoke(event);
            if (!(entity instanceof ServerPlayer player)
                || !DivineSkillTree.hasNode(player, "arcane_resonance")) return;
            long now = player.level().getGameTime();
            long last = player.getPersistentData().getLong(IRON_RESONANCE_KEY);
            if (last != 0L && now - last < 200L) return;
            player.getPersistentData().putLong(IRON_RESONANCE_KEY, now);
            boolean mastery = DivineSkillTree.hasNode(player, "arcane_mastery");
            player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION,
                mastery ? 160 : 100, mastery ? 1 : 0, true, false, true));
            DivineProgress.addFavor(player, 1);
        } catch (ReflectiveOperationException exception) {
            WorldsBeyond.LOGGER.debug("Unable to read Iron spell cast event.", exception);
        }
    }

    @SubscribeEvent
    public static void onCombatDamage(LivingHurtEvent event) {
        // Epic Fight uses its own damage pipeline and is handled by EpicFightCompat.
        if (event.getEntity() instanceof ServerPlayer defender
            && !event.getSource().getClass().getName().equals("yesman.epicfight.world.damagesource.EpicFightDamageSource")) {
            float multiplier = 1.0F;
            if (DivineSkillTree.hasNode(defender, "divine_guard")) multiplier -= 0.08F;
            if (DivineSkillTree.hasNode(defender, "unyielding_soul")) multiplier -= 0.07F;
            if (multiplier < 1.0F) event.setAmount(event.getAmount() * multiplier);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
            || player.tickCount % 100 != 0) return;
        if (DivineSkillTree.hasNode(player, "swift_step")) {
            player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 120,
                DivineSkillTree.hasNode(player, "wind_dancer") ? 1 : 0, true, false, true));
            if (DivineSkillTree.hasNode(player, "wind_dancer")) {
                player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.JUMP, 120, 0, true, false, true));
            }
        }
        if (DivineSkillTree.hasNode(player, "vital_spark")) {
            player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 80, 0, true, false, true));
        }
    }

    /**
     * Invokes the selected deity's unique ability. Upgrade nodes improve its
     * duration, power, area and cooldown without changing talent-book ranks.
     */
    public static boolean invokePatronAbility(ServerPlayer player) {
        if (!DivineProgress.hasPatron(player)) return false;
        net.minecraft.world.item.Item relic =
            WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player));
        if (relic == null) return false;
        net.minecraft.world.item.ItemStack held = player.getMainHandItem().is(relic)
            ? player.getMainHandItem()
            : (player.getOffhandItem().is(relic) ? player.getOffhandItem() : net.minecraft.world.item.ItemStack.EMPTY);
        return !held.isEmpty() && invokePatronAbility(player,
            DivineArtifactSystem.synchronizeHeldStack(player, held));
    }

    public static boolean invokePatronAbility(ServerPlayer player, int artifactTier) {
        if (!DivineProgress.hasPatron(player) || !DivineSkillTree.hasActivePatronAbility(player)
            || artifactTier <= 0) return false;
        DivineAbilityCatalog.Ability ability =
            DivineAbilityCatalog.byDeityId(DivineProgress.getPatron(player));
        if (ability == null) return false;

        long now = player.level().getGameTime();
        int skillRank = DivineSkillTree.abilityRank(player);
        int rank = Math.min(12, artifactTier + skillRank);
        int cooldown = Math.max(300,
            ability.cooldownTicks() - artifactTier * 75 - skillRank * 80);
        cooldown = DivineProgress.applyEnergyCooldownReduction(cooldown,
            DivineProgress.getAttributeValue(player, DivineProgress.Attribute.ENERGY));
        long nextUse = player.getPersistentData().getLong(COOLDOWN_KEY);
        if (now < nextUse) return false;

        player.getPersistentData().putLong(COOLDOWN_KEY, now + cooldown);
        int durationBonus = artifactTier * 45 + skillRank * 40
            + DivineProgress.getAttributeValue(player, DivineProgress.Attribute.INTELLIGENCE) / 4;
        int amplifierBonus = Math.min(3, (artifactTier - 1) / 3 + skillRank / 2);
        for (DivineAbilityCatalog.EffectSpec effect : ability.selfEffects()) {
            player.addEffect(new MobEffectInstance(effect.effect(),
                effect.durationTicks() + durationBonus,
                Math.min(3, effect.amplifier() + amplifierBonus), true, false, true));
        }

        if (ability.hostileEffect() != null) {
            double radius = ability.radius() + artifactTier * 0.6D + skillRank * 0.75D;
            double radiusSqr = radius * radius;
            List<Monster> targets = player.level().getEntitiesOfClass(Monster.class,
                player.getBoundingBox().inflate(radius),
                monster -> monster.isAlive() && monster.distanceToSqr(player) <= radiusSqr);
            for (Monster monster : targets) {
                monster.addEffect(new MobEffectInstance(ability.hostileEffect(),
                    ability.hostileDurationTicks() + durationBonus,
                    Math.min(2, ability.hostileAmplifier() + amplifierBonus), true, true, true));
            }
        }

        player.heal(artifactTier * 0.5F);
        if (DivineSkillTree.hasNode(player, "divine_avatar")) {
            player.heal(4.0F);
        }
        return true;
    }
}
