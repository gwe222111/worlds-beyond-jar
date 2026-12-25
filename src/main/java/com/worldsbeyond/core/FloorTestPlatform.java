package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/**
 * Temporary test layout: one 16x16 stone platform suspended in an otherwise
 * empty dimension. The normal themed terrain generator can replace this later.
 */
public final class FloorTestPlatform {
    public static final int PLATFORM_Y = 64;

    private FloorTestPlatform() {}

    public static void ensure(ServerLevel level) {
        BlockPos oldSpawn = level.getSharedSpawnPos();
        BlockPos center = new BlockPos(oldSpawn.getX(), PLATFORM_Y, oldSpawn.getZ());

        for (int x = FloorBounds.MIN_OFFSET; x <= FloorBounds.MAX_OFFSET; x++) {
            for (int z = FloorBounds.MIN_OFFSET; z <= FloorBounds.MAX_OFFSET; z++) {
                BlockPos pos = center.offset(x, 0, z);
                level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), 3);
            }
        }

        level.setDefaultSpawnPos(center.above(), 0.0F);
    }
}
