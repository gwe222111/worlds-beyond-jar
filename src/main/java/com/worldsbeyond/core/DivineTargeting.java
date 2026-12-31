package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shared hostile-target rules for divine abilities and relic effects.
 * Includes modded enemies implementing Enemy, plus mobs actively targeting the caster.
 */
public final class DivineTargeting {
    private DivineTargeting() {}

    public static boolean isHostile(ServerPlayer player, LivingEntity target) {
        if (player == null || target == null || target == player || !target.isAlive()
            || target instanceof Player || player.isAlliedTo(target)) {
            return false;
        }
        if (target instanceof Enemy) return true;
        return target instanceof Mob mob && mob.getTarget() == player;
    }

    /** Returns hostile targets in range, nearest first for deterministic chained effects. */
    public static List<LivingEntity> nearbyHostiles(ServerPlayer player, double radius) {
        if (player == null || player.level().isClientSide() || radius <= 0.0D) return List.of();
        double radiusSqr = radius * radius;
        List<LivingEntity> targets = new ArrayList<>(player.level().getEntitiesOfClass(
            LivingEntity.class,
            player.getBoundingBox().inflate(radius),
            target -> isHostile(player, target) && target.distanceToSqr(player) <= radiusSqr));
        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(player)));
        return targets;
    }
}
