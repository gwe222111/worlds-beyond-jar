package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Creates a small, guaranteed-safe arrival pad on top of generated terrain.
 * The pad is only the arrival point; the surrounding floor remains procedural.
 */
public final class FloorSpawnSite {
    private static final int CLEARANCE = 6;
    private static final int PAD_RADIUS = 3;

    private FloorSpawnSite() {}

    public static BlockPos ensure(ServerLevel level) {
        BlockPos shared = level.getSharedSpawnPos();
        int x = shared.getX();
        int z = shared.getZ();

        // Force the spawn chunk to generate before asking its heightmap for a surface.
        level.getChunk(x >> 4, z >> 4);
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int floorY = findSolidFloor(level, x, surfaceY, z);

        // A fallback above the terrain is safer than teleporting into an unknown block.
        if (floorY < level.getMinBuildHeight() + 2) {
            floorY = Math.max(level.getMinBuildHeight() + 8,
                Math.min(level.getMaxBuildHeight() - CLEARANCE - 2, level.getSeaLevel()));
        }

        for (int dx = -PAD_RADIUS; dx <= PAD_RADIUS; dx++) {
            for (int dz = -PAD_RADIUS; dz <= PAD_RADIUS; dz++) {
                BlockPos pad = new BlockPos(x + dx, floorY, z + dz);
                level.setBlock(pad, dx == 0 && dz == 0
                    ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                    : Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 3);
                for (int dy = 1; dy <= CLEARANCE; dy++) {
                    level.setBlock(pad.above(dy), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        BlockPos safeSpawn = new BlockPos(x, floorY, z);
        level.setDefaultSpawnPos(safeSpawn.above(), 0.0F);
        return safeSpawn;
    }

    private static int findSolidFloor(ServerLevel level, int x, int surfaceY, int z) {
        int start = Math.min(surfaceY - 1, level.getMaxBuildHeight() - CLEARANCE - 2);
        int min = Math.max(level.getMinBuildHeight() + 1, start - 64);
        for (int y = start; y >= min; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isFaceSturdy(level, pos, net.minecraft.core.Direction.UP)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }
}
