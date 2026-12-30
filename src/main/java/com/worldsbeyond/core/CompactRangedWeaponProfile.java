package com.worldsbeyond.core;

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

    private CompactRangedWeaponProfile() {}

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
