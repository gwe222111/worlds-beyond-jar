package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class FloorOneDimension {
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> FLOOR_ONE =
        net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.DIMENSION,
            new net.minecraft.resources.ResourceLocation(WorldsBeyond.MOD_ID, "floor_1")
        );

    private FloorOneDimension() {}

    /** Creates a small safe arrival platform; the first zone is temperate, not permanently snowy. */
    public static void prepareSpawn(ServerLevel level) {
        BlockPos center = new BlockPos(0, 100, 0);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setBlockAndUpdate(center.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setBlockAndUpdate(center.offset(x, -1, z), Blocks.DIRT.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(center.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center.above(2), Blocks.AIR.defaultBlockState());
    }
}
