package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Optional cross-mod bridge. No hard link to either optional mod is kept in
 * bytecode, so servers without Epic Fight or Ars Nouveau still load normally.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineSkillIntegrations {
    private static final String COOLDOWN_KEY = "WorldsBeyondPatronAbilityCooldown";
    private static final String ARS_RESONANCE_KEY = "WorldsBeyondArsResonanceTick";
    private static boolean bootstrapped;

    private DivineSkillIntegrations() {}

    public static void bootstrap() {
        if (bootstrapped) return;
        bootstrapped = true;
        if (ModList.get().isLoaded("ars_nouveau")) registerArsSpellListener();
        if (ModList.get().isLoaded("epicfight")) registerEpicFightListeners();
    }

    private static void registerArsSpellListener() {
        try {
            // Post fires after the spell's effects have been resolved successfully.
            Class<?> eventType = Class.forName("com.hollingsworth.arsnouveau.api.event.SpellResolveEvent$Post");
            // Resolve the public IEventBus interface rather than reflecting on the
            // concrete EventBus implementation class, which may be non-public.
            Class<?> eventBusType = Class.forName("net.minecraftforge.eventbus.api.IEventBus");
            Method addListener = eventBusType.getMethod(
                "addListener", EventPriority.class, boolean.class, Class.class, Consumer.class);
            Consumer<Object> listener = DivineSkillIntegrations::onArsSpellResolved;
            addListener.invoke(MinecraftForge.EVENT_BUS, EventPriority.NORMAL, false, eventType, listener);
            WorldsBeyond.LOGGER.info("Ars Nouveau divine resonance bridge registered.");
        } catch (ReflectiveOperationException | LinkageError exception) {
            WorldsBeyond.LOGGER.warn("Ars Nouveau spell-resolve bridge could not be registered; magic skill nodes remain inactive.", exception);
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

    private static void onArsSpellResolved(Object event) {
        try {
            Object entity = event.getClass().getField("shooter").get(event);
            if (!(entity instanceof ServerPlayer player)
                || !DivineSkillTree.hasNode(player, "arcane_resonance")) return;
            long now = player.level().getGameTime();
            long last = player.getPersistentData().getLong(ARS_RESONANCE_KEY);
            if (last != 0L && now - last < 200L) return;
            player.getPersistentData().putLong(ARS_RESONANCE_KEY, now);
            // A successful Ars Nouveau cast feeds the patron's arcane ward.
            boolean mastery = DivineSkillTree.hasNode(player, "arcane_mastery");
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, mastery ? 160 : 100,
                mastery ? 1 : 0, true, false, true));
            DivineProgress.addFavor(player, 1);
        } catch (ReflectiveOperationException exception) {
            WorldsBeyond.LOGGER.debug("Unable to read Ars Nouveau spell-cast event.", exception);
        }
    }

    @SubscribeEvent
    public static void onCombatDamage(LivingHurtEvent event) {
        // Epic Fight uses its own damage pipeline and is handled by EpicFightCompat.
        // Keep these defensive nodes for vanilla damage only to prevent double application.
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
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120,
                DivineSkillTree.hasNode(player, "wind_dancer") ? 1 : 0, true, false, true));
            if (DivineSkillTree.hasNode(player, "wind_dancer")) {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 120, 0, true, false, true));
            }
        }
        if (DivineSkillTree.hasNode(player, "vital_spark")) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0, true, false, true));
        }
    }

    public static boolean invokePatronAbility(ServerPlayer player) {
        if (!DivineProgress.hasPatron(player) || !DivineSkillTree.hasActivePatronAbility(player)) return false;
        long now = player.level().getGameTime();
        long nextUse = player.getPersistentData().getLong(COOLDOWN_KEY);
        if (now < nextUse) return false;
        player.getPersistentData().putLong(COOLDOWN_KEY, now + 1200L);
        DivineCatalog.Deity deity = DivineCatalog.byId(DivineProgress.getPatron(player));
        if (deity == null) return false;
        switch (deity.id()) {
            case "ares", "thor", "tyr", "susanoo", "morrigan", "lugh", "nezha", "durga", "marduk", "ishtar" ->
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
            case "athena", "vishnu", "anubis", "jade_emperor", "heimdall", "baldr" ->
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1));
            case "zeus", "perun", "raijin", "ra", "pele", "huitzilopochtli" -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
            }
            case "apollo", "freya", "isis", "mokosh", "dagda", "tane" ->
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 240, 1));
            case "hermes", "loki", "sun_wukong", "fuujin", "stribog", "quetzalcoatl" -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 2));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 240, 1));
            }
            case "odin", "thoth", "enki", "hecate", "shiva", "tezcatlipoca", "hades" -> {
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2));
                player.addEffect(new MobEffectInstance(MobEffects.LUCK, 240, 1));
            }
            default -> {
                switch (deity.focus()) {
                    case COMBAT -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
                    case DEFENSE -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1));
                    case MAGIC -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1));
                    case RECOVERY -> player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 240, 1));
                    case EXPLORATION -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 1));
                    case ELEMENTAL -> player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
                    case BALANCED -> {
                        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1));
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 1));
                    }
                }
            }
        }
        return true;
    }
}
