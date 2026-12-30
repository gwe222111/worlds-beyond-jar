package com.worldsbeyond.core;

/** Pure durability math for the cloak wear-and-repair system. */
public final class CloakDurabilityRules {
    public static final int MAX_DURABILITY = 100;
    public static final int COMBAT_WEAR = 1;
    public static final int SLEEP_WEAR = 2;
    public static final int STRING_REPAIR = 25;

    private CloakDurabilityRules() {}

    public static int damage(int current, int amount) {
        int bounded = clamp(current);
        if (amount <= 0) return bounded;
        return Math.max(0, bounded - amount);
    }

    public static int repair(int current, int amount) {
        int bounded = clamp(current);
        if (amount <= 0) return bounded;
        return Math.min(MAX_DURABILITY, bounded + amount);
    }

    public static boolean isUsable(int current) {
        return clamp(current) > 0;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(MAX_DURABILITY, value));
    }
}
