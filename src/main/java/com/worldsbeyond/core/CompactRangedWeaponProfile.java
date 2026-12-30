package com.worldsbeyond.core;

import net.minecraft.world.item.ItemStack;

/**
 * Shared balance profile for Eternal Tales compact bows and crossbows.
 *
 * The compact weapon keeps the original Eternal Tales ItemStack; this class
 * only defines the common balance multipliers used by the integration layer.
 */
public final class CompactRangedWeaponProfile {
    /** Compact shots deal 80% of the original weapon's damage. */
    public static final double DAMAGE_MULTIPLIER = 0.80D;

    /** Compact weapons complete their normal use/charge cycle 15% faster. */
    public static final double USE_SPEED_MULTIPLIER = 1.15D;

    public static final String COMPACT_NBT_TAG = "WorldsBeyondCompactRanged";

    private CompactRangedWeaponProfile() {}

    public static boolean isCompact(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasTag()
            && stack.getTag().getBoolean(COMPACT_NBT_TAG);
    }

    /** Returns a copy of the exact source stack with only the compact marker added. */
    public static ItemStack createCompactCopy(ItemStack original) {
        if (original == null || original.isEmpty()) return ItemStack.EMPTY;
        ItemStack compact = original.copyWithCount(1);
        compact.getOrCreateTag().putBoolean(COMPACT_NBT_TAG, true);
        return compact;
    }

    /** Carries the fractional 15% tick acceleration across whole server ticks. */
    public static boolean consumeExtraUseTick(int remainder) {
        int normalized = Math.max(0, Math.min(99, remainder));
        return normalized + 15 >= 100;
    }

    public static int nextUseTickRemainder(int remainder) {
        int normalized = Math.max(0, Math.min(99, remainder));
        return (normalized + 15) % 100;
    }

    public static double scaleDamage(double originalDamage) {
        if (!Double.isFinite(originalDamage) || originalDamage <= 0.0D) {
            return 0.0D;
        }
        return originalDamage * DAMAGE_MULTIPLIER;
    }

    /**
     * Converts a normal integer-tick duration to the compact duration.
     * Rounding is used because Minecraft actions advance in whole ticks.
     */
    public static int acceleratedUseTicks(int originalTicks) {
        if (originalTicks <= 0) {
            return originalTicks;
        }
        return Math.max(1, (int) Math.round(originalTicks / USE_SPEED_MULTIPLIER));
    }
}
