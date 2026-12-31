package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Shared 2048x2048 playable footprint for every Worlds Beyond floor. */
public final class FloorBounds {
    public static final int SIZE = 2048;
    public static final int MIN_OFFSET = -(SIZE / 2);
    public static final int MAX_OFFSET = MIN_OFFSET + SIZE - 1;

    private FloorBounds() {}

    /** Keep the dimension's actual vanilla border synchronized with the 2048x2048 floor bounds. */
    public static void ensureWorldBorder(ServerLevel level) {
        BlockPos center = level.getSharedSpawnPos();
        double expectedX = center.getX() + 0.5D;
        double expectedZ = center.getZ() + 0.5D;
        var border = level.getWorldBorder();
        if (Math.abs(border.getCenterX() - expectedX) > 0.01D
            || Math.abs(border.getCenterZ() - expectedZ) > 0.01D) {
            border.setCenter(expectedX, expectedZ);
        }
        if (Math.abs(border.getSize() - SIZE) > 0.01D) {
            border.setSize(SIZE);
        }
    }

    public static boolean contains(ServerLevel level, BlockPos pos, int margin) {
        BlockPos center = level.getSharedSpawnPos();
        return contains(center.getX(), center.getZ(), pos.getX(), pos.getZ(), margin);
    }

    /** Pure bounds check used by world logic and boundary regression tests. */
    public static boolean contains(int centerX, int centerZ, int x, int z, int margin) {
        int inset = Math.max(0, margin);
        int min = MIN_OFFSET + inset;
        int max = MAX_OFFSET - inset;
        return min <= max
            && x >= centerX + min && x <= centerX + max
            && z >= centerZ + min && z <= centerZ + max;
    }
}
