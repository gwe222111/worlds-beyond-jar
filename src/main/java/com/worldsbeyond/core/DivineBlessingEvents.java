package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side passive patron blessings. All effects are vanilla-safe and need no optional mod. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineBlessingEvents {
    private DivineBlessingEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;

        // Refresh title passives more frequently so switching or unequipping a title
        // does not leave its previous bonus active for several seconds.
        if (player.tickCount % 20 == 0) TitleProgress.applyTitleBlessing(player);
        if (player.tickCount % 100 != 0) return;

        // Import only newly earned Eternal Tales discipline progress into the shared path.
        int eternalXp = EternalTalesIntegration.synchronize(player);
        if (eternalXp > 0) WorldsBeyondNetwork.syncDivineSkillTree(player);
        if (!DivineProgress.hasPatron(player)) return;

        DivineCatalog.Deity deity = DivineCatalog.byId(DivineProgress.getPatron(player));
        if (deity == null) return;
        // Patron blessing strength follows permanent Divine Path milestones, not spendable favor.
        int stage = DivineProgress.pathStageIndex(DivineProgress.getPathLevel(player));
        int amplifier = stage >= 6 ? 2 : stage >= 3 ? 1 : 0;
        applyFocus(player, deity.focus(), amplifier);
        applySignature(player, deity.id(), amplifier);
        applyAttributeBlessings(player);
    }

    private static void applyFocus(ServerPlayer player, DivineCatalog.Focus focus, int amplifier) {
        switch (focus) {
            case COMBAT -> give(player, MobEffects.DAMAGE_BOOST, 120, amplifier);
            case MAGIC -> give(player, MobEffects.DIG_SPEED, 120, amplifier);
            case DEFENSE -> give(player, MobEffects.DAMAGE_RESISTANCE, 120, amplifier);
            case RECOVERY -> give(player, MobEffects.REGENERATION, 120, 0);
            case EXPLORATION -> give(player, MobEffects.MOVEMENT_SPEED, 120, amplifier);
            case ELEMENTAL -> give(player, MobEffects.FIRE_RESISTANCE, 120, 0);
            case BALANCED -> {
                give(player, MobEffects.DAMAGE_RESISTANCE, 120, 0);
                give(player, MobEffects.MOVEMENT_SPEED, 120, 0);
            }
        }
    }

    private static void applySignature(ServerPlayer player, String id, int amplifier) {
        switch (id) {
            case "zeus", "thor", "perun", "raijin" ->
                give(player, MobEffects.DAMAGE_BOOST, 120, amplifier);
            case "athena", "vishnu", "jade_emperor", "anubis" ->
                give(player, MobEffects.ABSORPTION, 120, amplifier);
            case "poseidon", "dragon_king", "tlaloc", "tangaroa" ->
                give(player, MobEffects.WATER_BREATHING, 120, 0);
            case "apollo", "amaterasu", "ra", "dazhbog", "shamash" ->
                give(player, MobEffects.NIGHT_VISION, 120, 0);
            case "hermes", "loki", "sun_wukong", "fuujin", "stribog" ->
                give(player, MobEffects.JUMP, 120, amplifier);
            case "hephaestus", "svarog", "pele", "huitzilopochtli" ->
                give(player, MobEffects.FIRE_RESISTANCE, 120, 0);
            case "odin", "thoth", "enki", "hecate", "shiva" ->
                give(player, MobEffects.LUCK, 120, 0);
            case "freya", "isis", "mokosh", "dagda", "tane" ->
                give(player, MobEffects.REGENERATION, 120, 0);
            case "heimdall", "baldr", "sobek" ->
                give(player, MobEffects.DAMAGE_RESISTANCE, 120, amplifier);
            case "cernunnos", "quetzalcoatl" ->
                give(player, MobEffects.SLOW_FALLING, 120, 0);
            case "ares", "morrigan", "marduk" ->
                give(player, MobEffects.DAMAGE_RESISTANCE, 120, amplifier);
            case "hades", "tsukuyomi", "tezcatlipoca" ->
                give(player, MobEffects.INVISIBILITY, 120, 0);
            case "tyr", "durga" ->
                give(player, MobEffects.ABSORPTION, 120, amplifier);
            case "hel", "izanagi", "hathor" ->
                give(player, MobEffects.ABSORPTION, 120, 0);
            case "set", "mara" ->
                give(player, MobEffects.FIRE_RESISTANCE, 120, 0);
            case "horus", "izanami" ->
                give(player, MobEffects.NIGHT_VISION, 120, 0);
            case "susanoo", "yarilo" ->
                give(player, MobEffects.MOVEMENT_SPEED, 120, amplifier);
            case "inari", "veles", "ganesha" ->
                give(player, MobEffects.LUCK, 120, amplifier);
            case "lugh" ->
                give(player, MobEffects.DIG_SPEED, 120, amplifier);
            case "nezha" ->
                give(player, MobEffects.JUMP, 120, amplifier);
            case "ishtar" ->
                give(player, MobEffects.REGENERATION, 120, 0);
            case "maui" ->
                give(player, MobEffects.DOLPHINS_GRACE, 120, 0);
            default -> { }
        }
    }

    /** Attribute investments have direct gameplay effects, capped to keep the late game readable. */
    private static void applyAttributeBlessings(ServerPlayer player) {
        applyAttributeEffect(player, DivineProgress.Attribute.STRENGTH, MobEffects.DAMAGE_BOOST, 25);
        applyAttributeEffect(player, DivineProgress.Attribute.PHYSIQUE, MobEffects.DAMAGE_RESISTANCE, 30);
        applyAttributeEffect(player, DivineProgress.Attribute.AGILITY, MobEffects.MOVEMENT_SPEED, 25);
        applyAttributeEffect(player, DivineProgress.Attribute.INTELLIGENCE, MobEffects.LUCK, 30);
        applyAttributeEffect(player, DivineProgress.Attribute.MEMORY, MobEffects.NIGHT_VISION, 50);
        applyAttributeEffect(player, DivineProgress.Attribute.CHARISMA, MobEffects.ABSORPTION, 30);
        applyAttributeEffect(player, DivineProgress.Attribute.ENERGY, MobEffects.JUMP, 25);
        applyAttributeEffect(player, DivineProgress.Attribute.ADVENTURE, MobEffects.DIG_SPEED, 25);
    }

    private static void applyAttributeEffect(ServerPlayer player,
            DivineProgress.Attribute attribute, MobEffect effect, int pointsPerRank) {
        int points = DivineProgress.getAttributeValue(player, attribute);
        if (points < pointsPerRank) return;
        int amplifier = Math.min(2, points / pointsPerRank - 1);
        give(player, effect, 120, amplifier);
    }

    private static void give(ServerPlayer player, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        // Never let a secondary patron/attribute blessing overwrite a stronger active tier.
        if (current != null && current.getAmplifier() > amplifier) return;
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, true, false, false));
    }

    /** Monster kills award banked training XP; spending that XP, not merely earning it, levels the path. */
    @SubscribeEvent
    public static void onHostileKilled(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;

        // Player rank and title milestones are independent from patron selection.
        PlayerQuestProgress.rewardMobKill(player, event.getEntity());
        if (!PlayerQuestProgress.isRewardEligibleMob(event.getEntity())) return;

        float maxHealth = event.getEntity().getMaxHealth();
        TitleProgress.recordMobKill(player, maxHealth >= 80.0F, maxHealth >= 200.0F);
        DivineQuestSystem.recordEnemyDefeat(player, event.getEntity());
        if (!DivineProgress.hasPatron(player)) return;

        int floor = Math.max(1, FloorProgress.get(player));
        int reward = 10 + Math.min(40, floor / 3);
        int favorReward = 1;

        // Reward elite and boss-class enemies too, not only oversized 500+ HP bosses.
        if (maxHealth >= 500.0F) {
            reward += 250 + floor * 5;
            favorReward = 50;
        } else if (maxHealth >= 200.0F) {
            reward += 100 + floor * 2;
            favorReward = 15;
        } else if (maxHealth >= 100.0F) {
            reward += 40 + floor;
            favorReward = 5;
        } else if (maxHealth >= 40.0F) {
            reward += 10 + Math.min(20, (int) (maxHealth / 4.0F));
        }

        DivineProgress.addFavor(player, favorReward);
        DivineProgress.addTrainingXP(player, reward);
        WorldsBeyondNetwork.syncDivineSkillTree(player);
    }
}
