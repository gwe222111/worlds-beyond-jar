package com.worldsbeyond.core;

/** Pure pocket bounds shared by tests and the Potion Belt item. */
public final class PotionBeltRules {
    public static final int POCKET_COUNT = 4;

    private PotionBeltRules() {}

    public static boolean isValidPocket(int pocket) {
        return pocket >= 0 && pocket < POCKET_COUNT;
    }
}
