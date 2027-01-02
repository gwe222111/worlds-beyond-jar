package com.worldsbeyond.core;

/**
 * Rules for the seven-stage Traveller's Camp territory.
 *
 * The camp starts at 128x128 blocks and expands symmetrically around its
 * saved center. This class is deliberately pure so the progression rules
 * can be tested without loading a Minecraft world.
 */
public final class CampTerritoryProgression {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 7;

    private static final int[] TERRITORY_SIZES = {
        128, 160, 192, 256, 320, 384, 512
    };

    private CampTerritoryProgression() {}

    public static int clampLevel(int level) {
        return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
    }

    public static int territorySize(int level) {
        return TERRITORY_SIZES[clampLevel(level) - 1];
    }

    public static int halfExtent(int level) {
        return territorySize(level) / 2;
    }

    public static boolean canUpgrade(int level) {
        return level >= MIN_LEVEL && level < MAX_LEVEL;
    }

    public static int nextLevel(int level) {
        return canUpgrade(level) ? level + 1 : clampLevel(level);
    }

    /**
     * Checks the square camp claim using inclusive lower and exclusive upper
     * bounds, avoiding overlap between adjacent territory chunks.
     */
    public static boolean contains(int centerX, int centerZ, int x, int z, int level) {
        int half = halfExtent(level);
        return x >= centerX - half && x < centerX + half
            && z >= centerZ - half && z < centerZ + half;
    }

    /** True when a block was outside the old claim but is inside the new one. */
    public static boolean newlyClaimed(int centerX, int centerZ, int x, int z, int oldLevel) {
        return canUpgrade(oldLevel)
            && !contains(centerX, centerZ, x, z, oldLevel)
            && contains(centerX, centerZ, x, z, nextLevel(oldLevel));
    }
}
