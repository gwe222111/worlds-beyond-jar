package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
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
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Optional cross-mod bridge. No hard link to either optional mod is kept in
 * bytecode, so servers without Epic Fight or Iron's Spells 'n Spellbooks still load normally.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineSkillIntegrations {
    private static final String COOLDOWN_KEY = "WorldsBeyondPatronAbilityCooldown";
    private static final String IRON_RESONANCE_KEY = "WorldsBeyondArcaneResonanceTick";
    private static final UUID MOBILITY_PASSIVE_MODIFIER =
        UUID.fromString("6b7e0f6a-6b5c-4c64-8a4d-8a6e8e1003");
    private static boolean bootstrapped;

    private DivineSkillIntegrations() {}

    /** Remaining game ticks on the selected patron ability cooldown. */
    public static int remainingPatronAbilityCooldownTicks(ServerPlayer player) {
        if (player == null) return 0;
        net.minecraft.nbt.CompoundTag persistent = player.getPersistentData();
        long now = player.level().getGameTime();
        long latest = persistent.getLong(COOLDOWN_KEY);
        // Include relic passive proc timers as well as the activated patron ability.
        for (String key : persistent.getAllKeys()) {
            if (key.startsWith("WorldsBeyondRelicProc_")) {
                latest = Math.max(latest, persistent.getLong(key));
            }
        }
        long remaining = latest - now;
        return (int) Math.max(0L, Math.min(32767L * 20L, remaining));
    }

    /** Seconds remaining on the god artifact ability shown in the sheath panel. */
    public static int remainingPatronAbilityCooldownSeconds(ServerPlayer player) {
        int ticks = remainingPatronAbilityCooldownTicks(player);
        return (int) Math.min(32767L, (ticks + 19L) / 20L);
    }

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

    private static ServerPlayer playerFromIronEvent(Object event) throws ReflectiveOperationException {
        for (String accessor : List.of("getPlayer", "getEntity")) {
            try {
                Object entity = event.getClass().getMethod(accessor).invoke(event);
                if (entity instanceof ServerPlayer player) return player;
            } catch (NoSuchMethodException ignored) {
                // Iron's event accessors differ between API revisions; try the next supported accessor.
            }
        }
        return null;
    }

    /** SpellOnCastEvent is posted before mana is deducted, so the discounted cost is authoritative. */
    private static void applyIronManaDiscount(Object event, ServerPlayer player) {
        int energy = DivineProgress.getAttributeValue(player, DivineProgress.Attribute.ENERGY);
        boolean arcaneEfficiency = DivineSkillTree.hasNode(player, "arcane_efficiency");
        if (energy <= 0 && !arcaneEfficiency) return;
        try {
            Object rawCost = event.getClass().getMethod("getManaCost").invoke(event);
            if (!(rawCost instanceof Number number)) return;
            int adjustedCost = DivineProgress.applyEnergyManaCostReduction(
                number.intValue(), energy);
            adjustedCost = DivineProgress.applyArcaneEfficiencyDiscount(
                adjustedCost, arcaneEfficiency);
            int passiveMagic = DivineSkillTree.passiveRanks(player, DivineSkillTree.Branch.MAGIC);
            int passiveDiscount = Math.min(10, passiveMagic);
            if (passiveDiscount > 0) {
                adjustedCost = Math.max(1, (adjustedCost * (100 - passiveDiscount) + 99) / 100);
            }
            for (Method method : event.getClass().getMethods()) {
                if (!method.getName().equals("setManaCost") || method.getParameterCount() != 1) continue;
                Class<?> parameter = method.getParameterTypes()[0];
                Object adjustedValue;
                if (parameter == int.class || parameter == Integer.class) adjustedValue = adjustedCost;
                else if (parameter == float.class || parameter == Float.class) adjustedValue = (float) adjustedCost;
                else if (parameter == double.class || parameter == Double.class) adjustedValue = (double) adjustedCost;
                else if (parameter == long.class || parameter == Long.class) adjustedValue = (long) adjustedCost;
                else continue;
                method.invoke(event, adjustedValue);
                return;
            }
        } catch (ReflectiveOperationException exception) {
            WorldsBeyond.LOGGER.debug("Iron spell mana-cost modifier is unavailable in this API revision.", exception);
        }
    }

    private static void onIronSpellCast(Object event) {
        try {
            ServerPlayer player = playerFromIronEvent(event);
            if (player == null || !DivineProgress.hasPatron(player)) return;

            // Energy reduces Iron's native mana cost without replacing its mana/cooldown systems.
            applyIronManaDiscount(event, player);

            int heldRelicTier = DivineArtifactSystem.getHeldArtifactTier(player);
            if (heldRelicTier > 0) DivineArtifactPowerCatalog.applyOnSpellCast(player, heldRelicTier);

            int magicMastery = DivineSkillTree.masteryTier(player, DivineSkillTree.Branch.MAGIC);
            boolean resonanceUnlocked = DivineSkillTree.hasNode(player, "arcane_resonance");
            if (!resonanceUnlocked && magicMastery <= 0) return;
            long now = player.level().getGameTime();
            long last = player.getPersistentData().getLong(IRON_RESONANCE_KEY);
            int resonanceCooldown = Math.max(120, 200 - magicMastery * 20);
            if (last != 0L && now - last < resonanceCooldown) return;
            player.getPersistentData().putLong(IRON_RESONANCE_KEY, now);

            boolean mastery = DivineSkillTree.hasNode(player, "arcane_mastery");
            int intelligence = DivineProgress.getAttributeValue(player, DivineProgress.Attribute.INTELLIGENCE);
            int artifactTier = DivineArtifactSystem.getHeldArtifactTier(player);
            int duration = Math.min(440, (mastery ? 160 : 100) + intelligence / 5
                + artifactTier * 12 + magicMastery * 40);
            int amplifier = Math.min(2, (mastery ? 1 : 0) + artifactTier / 4 + magicMastery / 2);
            player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION,
                duration, amplifier, true, false, true));
            if (magicMastery >= 2) {
                player.addEffect(new MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.REGENERATION, 80 + magicMastery * 20,
                    0, true, false, true));
            }
            if (resonanceUnlocked) {
                DivineProgress.addFavor(player, 1);
                // A successful arcane resonance also contributes training XP.
                DivineProgress.addTrainingXP(player, 8 + magicMastery * 2);
                WorldsBeyondNetwork.syncDivineSkillTree(player);
            }
        } catch (ReflectiveOperationException exception) {
            WorldsBeyond.LOGGER.debug("Unable to read Iron spell cast event.", exception);
        }
    }

    @SubscribeEvent
    public static void onCombatDamage(LivingHurtEvent event) {
        String sourceClass = event.getSource().getClass().getName();
        boolean epicFightDamage = sourceClass.startsWith("yesman.epicfight.world.damagesource.");
        boolean ironSpellDamage = sourceClass.startsWith("io.redspace.ironsspellbooks.damage.")
            && sourceClass.endsWith("SpellDamageSource");

        // Native Minecraft and Iron spell damage are modified here. Epic Fight uses its own event pipeline.
        if (!epicFightDamage && event.getSource().getEntity() instanceof ServerPlayer attacker
            && DivineProgress.hasPatron(attacker)) {
            float multiplier = ironSpellDamage
                ? DivineProgress.intelligenceSpellDamageMultiplier(
                    DivineProgress.getAttributeValue(attacker, DivineProgress.Attribute.INTELLIGENCE))
                : DivineProgress.strengthDamageMultiplier(
                    DivineProgress.getAttributeValue(attacker, DivineProgress.Attribute.STRENGTH));
            if (!ironSpellDamage && DivineSkillTree.hasNode(attacker, "warrior_heart")) {
                multiplier *= 1.05F;
            }
            DivineCatalog.Focus patronFocus = DivineProgress.getPatronFocus(attacker);
            int pathLevel = DivineProgress.getPathLevel(attacker);
            multiplier *= ironSpellDamage
                ? DivineProgress.patronSpellDamageMultiplier(patronFocus, pathLevel)
                : DivineProgress.patronPhysicalDamageMultiplier(patronFocus, pathLevel);

            DivineSkillTree.Branch offensiveBranch = ironSpellDamage
                ? DivineSkillTree.Branch.MAGIC : DivineSkillTree.Branch.COMBAT;
            int offensiveRanks = DivineSkillTree.passiveRanks(attacker, offensiveBranch);
            int offensiveMastery = DivineSkillTree.masteryTierForRanks(offensiveRanks);
            multiplier *= 1.0F + Math.min(0.10F, offensiveRanks * 0.01F);
            if (offensiveMastery >= 1 && event.getEntity().getMaxHealth() >= 100.0F) {
                multiplier *= 1.02F;
            }
            if (offensiveMastery >= 2
                && event.getEntity().getHealth() <= event.getEntity().getMaxHealth() * 0.50F) {
                multiplier *= 1.03F;
            }
            if (offensiveMastery >= 3 && event.getEntity().getMaxHealth() >= 100.0F) {
                multiplier *= 1.03F;
            }
            if (ironSpellDamage && DivineSkillTree.hasNode(attacker, "spell_echo")) {
                multiplier *= 1.08F;
            }
            if (DivineSkillTree.hasNode(attacker, "predator_instinct")
                && event.getEntity().getHealth() <= event.getEntity().getMaxHealth() * 0.35F) {
                multiplier *= 1.12F;
            }
            if (multiplier > 1.0F) event.setAmount(event.getAmount() * multiplier);
        }

        if (!epicFightDamage && event.getEntity() instanceof ServerPlayer defender
            && DivineProgress.hasPatron(defender)) {
            float multiplier = DivineProgress.physiqueDamageTakenMultiplier(
                DivineProgress.getAttributeValue(defender, DivineProgress.Attribute.PHYSIQUE));
            if (DivineSkillTree.hasNode(defender, "divine_guard")) multiplier *= 0.92F;
            if (DivineSkillTree.hasNode(defender, "unyielding_soul")) multiplier *= 0.93F;
            if (DivineSkillTree.hasNode(defender, "bastion_skin")) multiplier *= 0.95F;
            if (DivineSkillTree.hasNode(defender, "last_stand")
                && defender.getHealth() <= defender.getMaxHealth() * 0.30F) {
                multiplier *= 0.88F;
            }
            if (DivineSkillTree.hasNode(defender, "evasive_instinct") && defender.isSprinting()) {
                multiplier *= 0.94F;
            }
            int defensiveRanks = DivineSkillTree.passiveRanks(defender, DivineSkillTree.Branch.DEFENSE);
            int defensiveMastery = DivineSkillTree.masteryTierForRanks(defensiveRanks);
            multiplier *= 1.0F - Math.min(0.08F, defensiveRanks * 0.008F);
            multiplier *= DivineProgress.patronDamageTakenMultiplier(
                DivineProgress.getPatronFocus(defender), DivineProgress.getPathLevel(defender));
            if (defensiveMastery >= 1
                && event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile) {
                multiplier *= 0.95F;
            }
            if (defensiveMastery >= 2 && event.getSource().getEntity() instanceof Monster attacker
                && attacker.getMaxHealth() >= 100.0F) {
                multiplier *= 0.95F;
            }
            if (defensiveMastery >= 3 && defender.getHealth() <= defender.getMaxHealth() * 0.30F) {
                String emergencyKey = "WorldsBeyondBastionEmergencyWard";
                long now = defender.level().getGameTime();
                long readyAt = defender.getPersistentData().getLong(emergencyKey);
                if (now >= readyAt) {
                    multiplier *= 0.75F;
                    defender.getPersistentData().putLong(emergencyKey, now + 1200L);
                    defender.addEffect(new MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.ABSORPTION, 100, 1, true, false, true));
                }
            }
            if (multiplier < 1.0F) event.setAmount(event.getAmount() * multiplier);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
            || player.level().isClientSide()) return;

        // Pathfinder's stride automatically cushions long falls without changing normal jumps.
        if (DivineSkillTree.hasNode(player, "pathfinder_stride")
            && player.tickCount % 10 == 0 && player.fallDistance >= 4.0F
            && !player.isFallFlying()) {
            player.addEffect(new MobEffectInstance(
                net.minecraft.world.effect.MobEffects.SLOW_FALLING, 30, 0, true, false, true));
        }

        if (player.tickCount % 100 != 0) return;
        int mobilityRanks = DivineSkillTree.passiveRanks(player, DivineSkillTree.Branch.MOBILITY);
        int mobilityMastery = DivineSkillTree.masteryTierForRanks(mobilityRanks);
        var movementSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movementSpeed != null) {
            movementSpeed.removeModifier(MOBILITY_PASSIVE_MODIFIER);
            double focusSpeed = DivineProgress.patronMovementSpeedBonus(
                DivineProgress.getPatronFocus(player), DivineProgress.getPathLevel(player));
            double movementBonus = Math.min(0.10D,
                Math.min(0.05D, mobilityRanks * 0.005D)
                    + mobilityMastery * 0.005D + focusSpeed);
            if (movementBonus > 0.0D) {
                movementSpeed.addTransientModifier(new AttributeModifier(
                    MOBILITY_PASSIVE_MODIFIER, "Worlds Beyond mobility and patron mastery",
                    movementBonus, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
        if (DivineSkillTree.hasNode(player, "swift_step")) {
            int speedAmplifier = DivineSkillTree.hasNode(player, "wind_dancer") ? 1 : 0;
            player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 120,
                speedAmplifier, true, false, true));
            if (speedAmplifier > 0) {
                player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.JUMP, 120, 0,
                    true, false, true));
            }
        }

        int recoveryRanks = DivineSkillTree.passiveRanks(player, DivineSkillTree.Branch.RECOVERY);
        int recoveryMastery = DivineSkillTree.masteryTierForRanks(recoveryRanks);
        if (DivineSkillTree.hasNode(player, "vital_spark")) {
            int regenerationLevel = DivineSkillTree.hasNode(player, "vital_surge") ? 1 : 0;
            player.addEffect(new MobEffectInstance(
                net.minecraft.world.effect.MobEffects.REGENERATION, 80, regenerationLevel, true, false, true));
        }
        float focusHealing = DivineProgress.patronPeriodicHealingBonus(
            DivineProgress.getPatronFocus(player), DivineProgress.getPathLevel(player));
        float passiveHealing = Math.min(0.45F, recoveryRanks * 0.05F)
            + focusHealing + recoveryMastery * 0.05F;
        if (passiveHealing > 0.0F) player.heal(passiveHealing);
        if (recoveryMastery >= 3) {
            for (ServerPlayer ally : player.level().getEntitiesOfClass(ServerPlayer.class,
                player.getBoundingBox().inflate(6.0D),
                other -> other != player && other.isAlive() && player.isAlliedTo(other)
                    && other.distanceToSqr(player) <= 36.0D)) {
                ally.heal(0.5F);
            }
        }

        // The second recovery seal periodically cleanses common control and decay effects.
        if (recoveryMastery >= 2 && player.getHealth() <= player.getMaxHealth() * 0.65F) {
            String cleanseKey = "WorldsBeyondRecoveryCleanse";
            long now = player.level().getGameTime();
            long readyAt = player.getPersistentData().getLong(cleanseKey);
            if (now >= readyAt) {
                player.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
                player.removeEffect(net.minecraft.world.effect.MobEffects.WITHER);
                player.removeEffect(net.minecraft.world.effect.MobEffects.WEAKNESS);
                player.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
                player.getPersistentData().putLong(cleanseKey, now + 400L);
            }
        }
        // Adventure training improves loot luck at 25, 60 and 90 points.
        int luckAmplifier = DivineProgress.adventureLuckAmplifier(
            DivineProgress.getAttributeValue(player, DivineProgress.Attribute.ADVENTURE));
        if (luckAmplifier >= 0) {
            player.addEffect(new MobEffectInstance(
                net.minecraft.world.effect.MobEffects.LUCK, 120, luckAmplifier, true, false, true));
        }

        // A brief ward refreshes while the player is in danger.
        if (DivineSkillTree.hasNode(player, "sanctuary_pulse")
            && player.getHealth() <= player.getMaxHealth() * 0.50F) {
            player.addEffect(new MobEffectInstance(
                net.minecraft.world.effect.MobEffects.ABSORPTION, 120, 0, true, false, true));
        }
    }

    /** Activates one of the three separately unlocked Divine Path active skills. */
    public static boolean invokeActiveSkill(ServerPlayer player, String skillId) {
        if (player == null || skillId == null) return false;
        if ("patron_awakening".equals(skillId)) return invokePatronAbility(player);
        if (!DivineProgress.hasPatron(player) || !DivineSkillTree.hasNode(player, skillId)) return false;

        int artifactTier = DivineArtifactSystem.getHeldArtifactTier(player);
        if (artifactTier <= 0) return false;

        long now = player.level().getGameTime();
        String cooldownKey = "WorldsBeyondActiveSkillCooldown_" + skillId;
        long nextUse = player.getPersistentData().getLong(cooldownKey);
        if (now < nextUse) return false;

        int energy = DivineProgress.getAttributeValue(player, DivineProgress.Attribute.ENERGY);
        int divineRanks = DivineSkillTree.passiveRanks(player, DivineSkillTree.Branch.DIVINE);
        DivineCatalog.Focus patronFocus = DivineProgress.getPatronFocus(player);
        int pathLevel = DivineProgress.getPathLevel(player);
        if ("divine_burst".equals(skillId)) {
            int cooldown = Math.max(500, 2400 - artifactTier * 100 - energy * 5);
            cooldown = Math.max(300, cooldown * (100 - Math.min(15, divineRanks)) / 100);
            int combatMastery = DivineSkillTree.masteryTier(player, DivineSkillTree.Branch.COMBAT);
            double radius = 5.0D + artifactTier * 0.45D
                + DivineProgress.patronAbilityRadiusBonus(patronFocus, pathLevel);
            float damage = (5.0F + artifactTier * 1.25F
                + DivineProgress.getAttributeValue(player, DivineProgress.Attribute.STRENGTH) * 0.05F)
                * DivineProgress.patronAbilityPowerMultiplier(patronFocus, pathLevel)
                * (1.0F + combatMastery * 0.02F);
            List<LivingEntity> targets = DivineTargeting.nearbyHostiles(player, radius);
            if (targets.isEmpty()) return false;
            player.getPersistentData().putLong(cooldownKey, now + cooldown);
            for (LivingEntity target : targets) {
                target.hurt(player.damageSources().playerAttack(player), damage);
            }
            return true;
        }

        if ("divine_ward".equals(skillId)) {
            int cooldown = Math.max(500, 2600 - artifactTier * 100 - energy * 5);
            cooldown = Math.max(300, cooldown * (100 - Math.min(15, divineRanks)) / 100);
            int defenseMastery = DivineSkillTree.masteryTier(player, DivineSkillTree.Branch.DEFENSE);
            int durationBonus = DivineProgress.patronAbilityDurationBonus(patronFocus, pathLevel);
            player.getPersistentData().putLong(cooldownKey, now + cooldown);
            player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION,
                240 + artifactTier * 25 + durationBonus,
                Math.min(2, artifactTier / 4 + defenseMastery / 2), true, false, true));
            player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
                100 + artifactTier * 15 + durationBonus + defenseMastery * 20,
                defenseMastery >= 3 ? 1 : 0, true, false, true));
            player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION,
                100 + artifactTier * 15 + durationBonus, 0, true, false, true));
            float recoveryFocus = DivineProgress.patronPeriodicHealingBonus(patronFocus, pathLevel);
            player.heal(2.0F + artifactTier * 0.5F + recoveryFocus * 2.0F);
            return true;
        }
        return false;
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
        int divinePassiveRanks = DivineSkillTree.passiveRanks(player, DivineSkillTree.Branch.DIVINE);
        int divineMastery = DivineSkillTree.masteryTierForRanks(divinePassiveRanks);
        int patronMastery = DivineSkillTree.patronMasteryTier(player);
        int skillRank = DivineSkillTree.abilityRank(player) + divinePassiveRanks / 5
            + divineMastery + patronMastery;
        int rank = Math.min(12, artifactTier + skillRank);
        int cooldown = DivineAbilityCooldowns.scaledCooldownTicks(
            ability.cooldownTicks(), artifactTier, skillRank,
            DivineProgress.getAttributeValue(player, DivineProgress.Attribute.ENERGY),
            DivineSkillTree.hasNode(player, "celestial_reserve"), divinePassiveRanks);
        long nextUse = player.getPersistentData().getLong(COOLDOWN_KEY);
        if (now < nextUse) return false;

        player.getPersistentData().putLong(COOLDOWN_KEY, now + cooldown);
        int durationBonus = artifactTier * 45 + skillRank * 40 + divinePassiveRanks * 10
            + DivineProgress.getAttributeValue(player, DivineProgress.Attribute.INTELLIGENCE) / 4
            + DivineProgress.patronAbilityDurationBonus(
                DivineProgress.getPatronFocus(player), DivineProgress.getPathLevel(player));
        int amplifierBonus = Math.min(3, (artifactTier - 1) / 3 + skillRank / 2);
        for (DivineAbilityCatalog.EffectSpec effect : ability.selfEffects()) {
            player.addEffect(new MobEffectInstance(effect.effect(),
                effect.durationTicks() + durationBonus,
                Math.min(3, effect.amplifier() + amplifierBonus), true, false, true));
        }

        if (ability.hostileEffect() != null) {
            double radius = ability.radius() + artifactTier * 0.6D + skillRank * 0.75D
                + DivineProgress.patronAbilityRadiusBonus(
                    DivineProgress.getPatronFocus(player), DivineProgress.getPathLevel(player));
            List<LivingEntity> targets = DivineTargeting.nearbyHostiles(player, radius);
            for (LivingEntity target : targets) {
                target.addEffect(new MobEffectInstance(ability.hostileEffect(),
                    ability.hostileDurationTicks() + durationBonus,
                    Math.min(2, ability.hostileAmplifier() + amplifierBonus), true, true, true));
            }
        }

        // Add the deity's signature action on top of its existing rank-scaled effects.
        DivineAbilityExecution.execute(player, ability.deityId(), artifactTier,
            skillRank, durationBonus, amplifierBonus);

        player.heal(artifactTier * 0.5F);
        if (DivineSkillTree.hasNode(player, "divine_avatar")) {
            player.heal(4.0F);
        }
        return true;
    }
}
