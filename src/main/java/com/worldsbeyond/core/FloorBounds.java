package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Shared 128x128 playable footprint for every Worlds Beyond floor. */
public final class FloorBounds {
    public static final int SIZE = 128;
    public static final int HALF_SIZE = SIZE / 2;

    private FloorBounds() {}

    public static boolean contains(ServerLevel level, BlockPos pos, int margin) {
        BlockPos center = level.getSharedSpawnPos();
        int limit = HALF_SIZE - Math.max(0, margin);
        return Math.abs(pos.getX() - center.getX()) <= limit
            && Math.abs(pos.getZ() - center.getZ()) <= limit;
    }
}
