package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Server-side signature actions for the 65 patron abilities. The common effect
 * layer remains in DivineSkillIntegrations; this class adds each deity's own
 * signature event without depending on optional combat mods.
 */
public final class DivineAbilityExecution {
    private DivineAbilityExecution() {}

    private static List<LivingEntity> enemies(ServerPlayer player, double radius) {
        return DivineTargeting.nearbyHostiles(player, radius);
    }

    private static void pulse(ServerPlayer player, double radius, float damage,
                              MobEffect debuff, int duration, int amplifier,
                              double knockback, int fireSeconds) {
        for (LivingEntity mob : enemies(player, radius)) {
            if (damage > 0) mob.hurt(player.damageSources().playerAttack(player), damage);
            if (debuff != null) mob.addEffect(new MobEffectInstance(
                debuff, duration, amplifier, true, true, true));
            if (fireSeconds > 0) mob.setSecondsOnFire(fireSeconds);
            if (knockback > 0) {
                Vec3 away = mob.position().subtract(player.position());
                if (away.lengthSqr() > 0.001D) {
                    away = away.normalize();
                    mob.push(away.x * knockback, 0.18D + knockback * 0.12D, away.z * knockback);
                }
            }
        }
    }

    private static void lightning(ServerPlayer player, int count, double radius, float bonusDamage) {
        List<LivingEntity> targets = enemies(player, radius);
        int struck = 0;
        for (LivingEntity target : targets) {
            if (struck++ >= count) break;
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(player.level());
            if (bolt == null) continue;
            bolt.moveTo(target.getX(), target.getY(), target.getZ());
            bolt.setCause(player);
            player.serverLevel().addFreshEntity(bolt);
            if (bonusDamage > 0) target.hurt(player.damageSources().playerAttack(player), bonusDamage);
        }
    }

    private static void dash(ServerPlayer player, double speed, double lift, int slowFallTicks) {
        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0, look.z);
        if (horizontal.lengthSqr() < 0.001D) horizontal = new Vec3(0, 0, 1);
        horizontal = horizontal.normalize();
        int agility = DivineProgress.getAttributeValue(player, DivineProgress.Attribute.AGILITY);
        double agilityScale = 1.0D + agility * 0.0015D;
        double trainedSpeed = speed * agilityScale;
        double trainedLift = lift * (1.0D + agility * 0.0008D);
        Vec3 current = player.getDeltaMovement();
        player.setDeltaMovement(horizontal.x * trainedSpeed, Math.max(current.y, trainedLift),
            horizontal.z * trainedSpeed);
        player.hurtMarked = true;
        if (slowFallTicks > 0) player.addEffect(new MobEffectInstance(
            net.minecraft.world.effect.MobEffects.SLOW_FALLING, slowFallTicks, 0, true, false, false));
    }

    private static void ward(ServerPlayer player, int tier, int duration, int resistanceAmp) {
        int physique = DivineProgress.getAttributeValue(player, DivineProgress.Attribute.PHYSIQUE);
        int defenseMastery = DivineSkillTree.masteryTier(player, DivineSkillTree.Branch.DEFENSE);
        int absorptionAmplifier = Math.min(3, tier / 3 + physique / 50 + defenseMastery / 2);
        int resistanceAmplifier = Math.min(3, resistanceAmp + physique / 66 + defenseMastery / 2);
        int trainedDuration = duration + physique * 2 + defenseMastery * 20;
        player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION,
            trainedDuration + tier * 20, absorptionAmplifier, true, false, false));
        player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
            trainedDuration, resistanceAmplifier, true, false, false));
    }

    private static void healParty(ServerPlayer player, double radius, float amount,
                                  int regenerationTicks, boolean cleanse) {
        int charisma = DivineProgress.getAttributeValue(player, DivineProgress.Attribute.CHARISMA);
        int recoveryMastery = DivineSkillTree.masteryTier(player, DivineSkillTree.Branch.RECOVERY);
        double trainedRadius = radius + charisma * 0.015D + recoveryMastery * 0.5D;
        float trainedHealing = amount * (1.0F + charisma * 0.0012F + recoveryMastery * 0.025F);
        List<ServerPlayer> allies = player.level().getEntitiesOfClass(ServerPlayer.class,
            player.getBoundingBox().inflate(trainedRadius),
            other -> other.isAlive() && other.distanceToSqr(player) <= trainedRadius * trainedRadius
                && (other == player || player.isAlliedTo(other)));
        for (ServerPlayer ally : allies) {
            ally.heal(trainedHealing);
            if (regenerationTicks > 0) ally.addEffect(new MobEffectInstance(
                net.minecraft.world.effect.MobEffects.REGENERATION, regenerationTicks, 0, true, false, false));
            ally.addEffect(new MobEffectInstance(
                net.minecraft.world.effect.MobEffects.ABSORPTION, 100, 0, true, false, false));
            if (cleanse) {
                ally.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
                ally.removeEffect(net.minecraft.world.effect.MobEffects.WITHER);
                ally.removeEffect(net.minecraft.world.effect.MobEffects.WEAKNESS);
                ally.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
                ally.removeEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
            }
        }
    }

    private static void mark(ServerPlayer player, double radius, MobEffect effect, int ticks, int amp) {
        for (LivingEntity mob : enemies(player, radius)) {
            mob.addEffect(new MobEffectInstance(effect, ticks, amp, true, true, true));
        }
    }

    /** Distinct visual signature for each patron family, visible to nearby players. */
    private static void emitSignatureParticles(ServerPlayer player, String deityId, int rank) {
        ParticleOptions particle = switch (deityId) {
            case "zeus", "thor", "raijin", "perun" -> ParticleTypes.ELECTRIC_SPARK;
            case "poseidon", "sobek", "dragon_king", "tangaroa", "tlaloc", "maui" -> ParticleTypes.SPLASH;
            case "apollo", "ra", "amaterasu", "huitzilopochtli", "dazhbog", "shamash",
                 "pele", "svarog", "hephaestus" -> ParticleTypes.FLAME;
            case "freya", "isis", "hathor", "mokosh", "dagda", "vishnu", "tane",
                 "baldr", "ganesha" -> ParticleTypes.HEART;
            case "hades", "hecate", "hel", "mara", "tsukuyomi", "izanami",
                 "tezcatlipoca", "anubis" -> ParticleTypes.SOUL;
            case "odin", "thoth", "veles", "enki", "shiva", "izanagi", "inari",
                 "jade_emperor" -> ParticleTypes.ENCHANT;
            case "hermes", "loki", "horus", "fuujin", "stribog", "sun_wukong",
                 "quetzalcoatl", "cernunnos", "set" -> ParticleTypes.CLOUD;
            case "athena", "ares", "tyr", "susanoo", "morrigan", "lugh", "nezha",
                 "durga", "marduk", "ishtar", "yarilo" -> ParticleTypes.CRIT;
            case "heimdall" -> ParticleTypes.END_ROD;
            default -> ParticleTypes.END_ROD;
        };
        int count = 12 + Math.max(1, Math.min(12, rank)) * 3;
        double spread = 0.45D + Math.min(12, rank) * 0.04D;
        player.serverLevel().sendParticles(particle, player.getX(), player.getY() + 1.0D,
            player.getZ(), count, spread, 0.65D, spread, 0.035D);
    }

    /** Applies the deity-specific action. Rank and skill progression scale its power. */
    public static void execute(ServerPlayer player, String deityId, int tier,
                               int skillRank, int durationBonus, int amplifierBonus) {
        int rank = Math.max(1, tier + skillRank);
        // Rank is the shared mastery measure: artifact rank and Divine Path upgrades
        // now scale the signature action itself, not only its supporting potion effects.
        DivineCatalog.Focus focus = DivineProgress.getPatronFocus(player);
        int pathLevel = DivineProgress.getPathLevel(player);
        int dominionEvolution = DivineEvolutionProgress.branchCount(player, 1);
        int wardEvolution = DivineEvolutionProgress.branchCount(player, 2);
        int graceEvolution = DivineEvolutionProgress.branchCount(player, 3);
        double radius = Math.min(13.5D, 4.8D + rank * 0.52D
            + DivineProgress.patronAbilityRadiusBonus(focus, pathLevel)
            + EvolutionTreeRules.divineRadiusBonusBlocks(graceEvolution));
        int strength = DivineProgress.getAttributeValue(player, DivineProgress.Attribute.STRENGTH);
        float hit = (2.5F + rank * 0.82F)
            * DivineProgress.patronAbilityPowerMultiplier(focus, pathLevel)
            * DivineProgress.strengthDamageMultiplier(strength)
            * EvolutionTreeRules.divineDamageMultiplier(dominionEvolution);
        int duration = 80 + Math.min(420, durationBonus) + rank * 8
            + EvolutionTreeRules.divineDurationBonusTicks(wardEvolution);

        switch (deityId) {
            case "zeus" -> { lightning(player, 3, radius + 2, hit); pulse(player, radius, 0, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 1, 0, 0); }
            case "athena" -> { ward(player, tier, 220 + durationBonus, 1); pulse(player, radius, 0, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.35D, 0); }
            case "ares" -> { pulse(player, radius, hit * 1.6F, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 1, 0.55D, 0); player.heal(tier * 0.35F); }
            case "poseidon" -> { pulse(player, radius + 1, hit, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 1, 1.05D, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DOLPHINS_GRACE, duration + 100, 1, true, false, false)); }
            case "apollo" -> { healParty(player, radius + 2, 2.0F + tier * 0.55F, duration, false); pulse(player, radius, hit * 0.5F, net.minecraft.world.effect.MobEffects.GLOWING, duration, 0, 0, 2); }
            case "hephaestus" -> { pulse(player, radius, hit, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.35D, 5); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SPEED, duration, 1 + amplifierBonus, true, false, false)); }
            case "hermes" -> { dash(player, 1.55D + tier * 0.12D, 0.32D + tier * 0.025D, duration + 100); pulse(player, 3.0D, hit * 0.5F, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 50, 0, 0.3D, 0); }
            case "hades" -> { pulse(player, radius, hit, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 1, 0, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 80 + durationBonus / 2, 0, true, false, false)); player.heal(Math.min(8.0F, enemies(player, radius).size() * 0.65F)); }
            case "hecate" -> { mark(player, radius, net.minecraft.world.effect.MobEffects.BLINDNESS, duration, 0); mark(player, radius, net.minecraft.world.effect.MobEffects.GLOWING, duration, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, duration + 100, 0, true, false, false)); }
            case "odin" -> { mark(player, radius + 2, net.minecraft.world.effect.MobEffects.GLOWING, duration + 80, 0); ward(player, tier, duration, 0); }
            case "thor" -> { lightning(player, 1 + Math.min(3, tier / 2), radius + 1, hit * 1.5F); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, duration, 1 + amplifierBonus, true, false, false)); }
            case "freya" -> healParty(player, radius + 3, 3.0F + tier * 0.65F, duration + 100, true);
            case "tyr" -> { ward(player, tier, duration + 120, 1); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, duration, 1, true, false, false)); }
            case "heimdall" -> { mark(player, radius + 3, net.minecraft.world.effect.MobEffects.GLOWING, duration + 120, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, duration + 160, 0, true, false, false)); }
            case "loki" -> { player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, duration, 0, true, false, false)); dash(player, 1.1D + tier * 0.08D, 0.12D, 50); mark(player, radius, net.minecraft.world.effect.MobEffects.GLOWING, 60, 0); }
            case "baldr" -> { ward(player, tier, duration + 160, 1); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, duration, 1, true, false, false)); }
            case "hel" -> { pulse(player, radius, hit * 0.6F, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration + 40, 3, 0.15D, 0); ward(player, tier, duration, 0); }
            case "ra" -> { pulse(player, radius + 1, hit, net.minecraft.world.effect.MobEffects.GLOWING, duration, 0, 0.3D, 6); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, duration + 100, 0, true, false, false)); }
            case "anubis" -> { for (LivingEntity mob : enemies(player, radius)) { mob.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, duration, 0, true, true, true)); if (mob.getHealth() <= mob.getMaxHealth() * 0.4F) mob.hurt(player.damageSources().playerAttack(player), hit * 2.0F); } ward(player, tier, duration, 0); }
            case "isis" -> healParty(player, radius + 3, 3.5F + tier * 0.6F, duration + 120, true);
            case "set" -> { pulse(player, radius + 1, hit, net.minecraft.world.effect.MobEffects.BLINDNESS, duration / 2, 0, 1.0D, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration, 1, true, false, false)); }
            case "horus" -> { dash(player, 1.35D + tier * 0.1D, 0.42D, duration); pulse(player, 4.0D, hit, net.minecraft.world.effect.MobEffects.GLOWING, duration, 0, 0.6D, 0); }
            case "thoth" -> { mark(player, radius + 2, net.minecraft.world.effect.MobEffects.GLOWING, duration + 100, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SPEED, duration + 100, 1, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.LUCK, duration + 100, 2, true, false, false)); }
            case "hathor" -> healParty(player, radius + 4, 4.0F + tier * 0.75F, duration + 120, true);
            case "sobek" -> { pulse(player, radius, hit, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 1, 0.8D, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, duration + 160, 0, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 1, true, false, false)); }
            case "amaterasu" -> { pulse(player, radius, hit, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.25D, 7); healParty(player, radius, 1.5F + tier * 0.25F, duration, false); }
            case "susanoo" -> { pulse(player, radius + 2, hit, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 1, 1.25D, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration, 2, true, false, false)); }
            case "tsukuyomi" -> { mark(player, radius, net.minecraft.world.effect.MobEffects.BLINDNESS, duration, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, duration, 0, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, duration + 100, 0, true, false, false)); }
            case "izanagi" -> { player.removeEffect(net.minecraft.world.effect.MobEffects.POISON); player.removeEffect(net.minecraft.world.effect.MobEffects.WITHER); player.removeEffect(net.minecraft.world.effect.MobEffects.WEAKNESS); ward(player, tier, duration + 120, 1); player.heal(2.0F + tier); }
            case "izanami" -> { mark(player, radius + 1, net.minecraft.world.effect.MobEffects.WEAKNESS, duration + 80, 1); mark(player, radius, net.minecraft.world.effect.MobEffects.GLOWING, duration, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 70, 0, true, false, false)); }
            case "inari" -> { player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.LUCK, duration + 160, 2 + amplifierBonus, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration, 1, true, false, false)); player.heal(tier * 0.5F); }
            case "raijin" -> { lightning(player, Math.min(6, 2 + tier), radius + 2, hit); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration, 1, true, false, false)); }
            case "fuujin" -> { pulse(player, radius, hit * 0.4F, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 0, 1.1D, 0); dash(player, 0.85D + tier * 0.07D, 0.8D + tier * 0.04D, duration + 100); }
            case "perun" -> { lightning(player, 2 + tier / 3, radius + 1, hit * 1.2F); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 1, true, false, false)); }
            case "veles" -> { int drained = enemies(player, radius).size(); pulse(player, radius, hit, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 1, 0, 0); player.heal(Math.min(8.0F, drained * (0.8F + tier * 0.15F))); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION, duration, 1, true, false, false)); }
            case "mokosh" -> { healParty(player, radius + 3, 2.5F + tier * 0.55F, duration + 100, true); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 0, true, false, false)); }
            case "svarog" -> { pulse(player, radius, hit * 1.2F, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.45D, 6); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, duration + 120, 0, true, false, false)); }
            case "dazhbog" -> { healParty(player, radius + 2, 2.0F + tier * 0.45F, duration + 80, false); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, duration + 120, 0, true, false, false)); }
            case "stribog" -> { dash(player, 1.65D + tier * 0.1D, 0.4D, duration + 140); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration, 2, true, false, false)); }
            case "mara" -> { pulse(player, radius, hit * 0.25F, net.minecraft.world.effect.MobEffects.BLINDNESS, duration, 0, 0.4D, 0); mark(player, radius, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 2); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 80, 0, true, false, false)); }
            case "yarilo" -> { player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, duration, 2, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration, 1, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, duration, 1, true, false, false)); }
            case "dagda" -> healParty(player, radius + 4, 3.0F + tier * 0.7F, duration + 100, true);
            case "morrigan" -> { mark(player, radius + 1, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 1); mark(player, radius, net.minecraft.world.effect.MobEffects.GLOWING, duration + 120, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, duration, 2, true, false, false)); }
            case "lugh" -> { player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, duration + 80, 1 + amplifierBonus, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SPEED, duration + 80, 1, true, false, false)); mark(player, radius, net.minecraft.world.effect.MobEffects.GLOWING, duration, 0); }
            case "cernunnos" -> { player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration + 100, 1, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, duration, 1, true, false, false)); pulse(player, radius, 0, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 0, 0, 0); }
            case "jade_emperor" -> { ward(player, tier, duration + 180, 2); pulse(player, radius, 0, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.5D, 0); }
            case "nezha" -> { dash(player, 1.5D + tier * 0.1D, 0.55D, duration); pulse(player, 4.5D, hit, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.9D, 4); }
            case "dragon_king" -> { pulse(player, radius + 2, hit, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration + 60, 1, 1.1D, 0); ward(player, tier, duration, 1); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, duration + 160, 0, true, false, false)); }
            case "sun_wukong" -> { dash(player, 1.8D + tier * 0.11D, 0.65D, duration + 100); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 50, 0, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.JUMP, duration, 2, true, false, false)); }
            case "shiva" -> { pulse(player, radius + 1, hit * 1.8F, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 1, 1.0D, 5); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 1, true, false, false)); }
            case "vishnu" -> { healParty(player, radius + 3, 2.5F + tier * 0.65F, duration + 120, true); ward(player, tier, duration + 100, 1); }
            case "durga" -> { player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, duration, 2, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 1, true, false, false)); pulse(player, radius, hit, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 1, 0.5D, 0); }
            case "ganesha" -> { player.removeEffect(net.minecraft.world.effect.MobEffects.POISON); player.removeEffect(net.minecraft.world.effect.MobEffects.WITHER); player.removeEffect(net.minecraft.world.effect.MobEffects.WEAKNESS); player.heal(3.0F + tier); pulse(player, radius, 0, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 0, 1.0D, 0); }
            case "quetzalcoatl" -> { dash(player, 0.95D + tier * 0.07D, 1.0D + tier * 0.05D, duration + 180); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration, 1, true, false, false)); }
            case "huitzilopochtli" -> { pulse(player, radius + 1, hit * 1.2F, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.55D, 7); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, duration + 120, 0, true, false, false)); }
            case "tezcatlipoca" -> { mark(player, radius, net.minecraft.world.effect.MobEffects.BLINDNESS, duration, 0); mark(player, radius, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 1); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, duration, 0, true, false, false)); }
            case "tlaloc" -> { healParty(player, radius + 3, 1.8F + tier * 0.45F, duration + 80, false); pulse(player, radius, hit * 0.35F, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 1, 0, 0); }
            case "marduk" -> { for (LivingEntity mob : enemies(player, radius)) { float multiplier = mob.getMaxHealth() >= 100.0F ? 2.2F : 1.0F; mob.hurt(player.damageSources().playerAttack(player), hit * multiplier); mob.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, true, true, true)); } ward(player, tier, duration, 1); }
            case "ishtar" -> { pulse(player, radius, hit, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.25D, 0); player.heal(3.0F + tier); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, duration, 1, true, false, false)); }
            case "enki" -> { player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.LUCK, duration + 120, 2, true, false, false)); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, duration + 180, 0, true, false, false)); ward(player, tier, duration, 0); }
            case "shamash" -> { mark(player, radius + 2, net.minecraft.world.effect.MobEffects.GLOWING, duration + 120, 0); pulse(player, radius, hit * 0.8F, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0, 5); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, duration + 120, 0, true, false, false)); }
            case "maui" -> { pulse(player, radius, hit * 1.25F, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 0, 1.35D, 0); ward(player, tier, duration, 0); }
            case "pele" -> { pulse(player, radius + 1, hit * 1.5F, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.75D, 8); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, duration + 160, 0, true, false, false)); }
            case "tangaroa" -> { pulse(player, radius + 2, hit * 0.65F, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 1, 1.0D, 0); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, duration + 180, 0, true, false, false)); ward(player, tier, duration + 80, 1); }
            case "tane" -> { healParty(player, radius + 3, 2.2F + tier * 0.5F, duration + 100, true); player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, duration, 1, true, false, false)); mark(player, radius, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, duration, 0); }
            default -> pulse(player, radius, hit, net.minecraft.world.effect.MobEffects.WEAKNESS, duration, 0, 0.35D, 0);
        }
        emitSignatureParticles(player, deityId, rank);
    }
}
