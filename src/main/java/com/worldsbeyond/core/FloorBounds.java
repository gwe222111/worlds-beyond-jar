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
        level.getWorldBorder().setCenter(center.getX() + 0.5D, center.getZ() + 0.5D);
        if (Math.abs(level.getWorldBorder().getSize() - SIZE) > 0.01D) {
            level.getWorldBorder().setSize(SIZE);
        }
    }

    public static boolean contains(ServerLevel level, BlockPos pos, int margin) {
        BlockPos center = level.getSharedSpawnPos();
        int inset = Math.max(0, margin);
        int min = MIN_OFFSET + inset;
        int max = MAX_OFFSET - inset;
        return pos.getX() >= center.getX() + min && pos.getX() <= center.getX() + max
            && pos.getZ() >= center.getZ() + min && pos.getZ() <= center.getZ() + max;
    }
}
