package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/** Server-side terrain sampling and per-player discovery for the Explorer Atlas. */
public final class AtlasTerrainMap {
    public static final int SIZE = 33;
    public static final int CELLS = SIZE * SIZE;
    public static final int BLOCKS_PER_CELL = 128;
    private static final String ROOT = "WorldsBeyondAtlas";
    private static final String EXPLORED = "ExploredTerrain";

    public record Snapshot(byte[] biomes, byte[] heights) {}

    private AtlasTerrainMap() {}

    public static Snapshot empty() {
        return new Snapshot(new byte[CELLS], new byte[CELLS]);
    }

    public static Snapshot sample(ServerPlayer player, ServerLevel level, int floor,
                                  int centerX, int centerZ, boolean revealNearby) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT, 10)) data.put(ROOT, new CompoundTag());
        CompoundTag atlas = data.getCompound(ROOT);
        CompoundTag explored = atlas.getCompound(EXPLORED);
        String floorKey = "floor_" + floor;
        CompoundTag floorExplored = explored.getCompound(floorKey);

        if (revealNearby) {
            int cellX = Math.floorDiv((int) Math.floor(player.getX()), BLOCKS_PER_CELL);
            int cellZ = Math.floorDiv((int) Math.floor(player.getZ()), BLOCKS_PER_CELL);
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int worldX = (cellX + dx) * BLOCKS_PER_CELL + BLOCKS_PER_CELL / 2;
                    int worldZ = (cellZ + dz) * BLOCKS_PER_CELL + BLOCKS_PER_CELL / 2;
                    BlockPos probe = new BlockPos(worldX, level.getMinBuildHeight(), worldZ);
                    if (level.hasChunkAt(probe)) {
                        floorExplored.putBoolean(cellKey(cellX + dx, cellZ + dz), true);
                    }
                }
            }
            explored.put(floorKey, floorExplored);
            atlas.put(EXPLORED, explored);
        }

        byte[] biomes = new byte[CELLS];
        byte[] heights = new byte[CELLS];
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                int worldX = centerX + (column - SIZE / 2) * BLOCKS_PER_CELL;
                int worldZ = centerZ + (row - SIZE / 2) * BLOCKS_PER_CELL;
                int cellX = Math.floorDiv(worldX, BLOCKS_PER_CELL);
                int cellZ = Math.floorDiv(worldZ, BLOCKS_PER_CELL);
                if (!floorExplored.getBoolean(cellKey(cellX, cellZ))) continue;

                BlockPos probe = new BlockPos(worldX, level.getMinBuildHeight(), worldZ);
                if (!level.hasChunkAt(probe)) continue;
                int surfaceY = level.getHeight(
                    net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, worldX, worldZ);
                BlockPos surface = new BlockPos(worldX, surfaceY - 1, worldZ);
                var holder = level.getBiome(surface);
                Biome biome = holder.value();
                biomes[row * SIZE + column] = (byte) classify(holder, biome);
                int range = Math.max(1, level.getMaxBuildHeight() - level.getMinBuildHeight());
                int normalized = (int) (((long) (surfaceY - level.getMinBuildHeight()) * 255L) / range);
                heights[row * SIZE + column] =
                    (byte) Math.max(0, Math.min(255, normalized));
            }
        }
        player.getPersistentData().put(ROOT, atlas);
        return new Snapshot(biomes, heights);
    }

    private static int classify(net.minecraft.core.Holder<Biome> holder, Biome biome) {
        if (holder.is(BiomeTags.IS_OCEAN)) return 1;
        if (holder.is(BiomeTags.IS_RIVER)) return 2;
        if (biome.getBaseTemperature() <= 0.15F) return 6;
        if (biome.getPrecipitation() == Biome.Precipitation.NONE
            && biome.getBaseTemperature() >= 1.0F) return 5;
        if (biome.getBaseTemperature() >= 0.85F
            && biome.getPrecipitation() == Biome.Precipitation.RAIN) return 4;
        if (biome.getPrecipitation() == Biome.Precipitation.RAIN
            && biome.getBaseTemperature() >= 0.45F) return 3;
        return 9;
    }

    private static String cellKey(int x, int z) {
        return x + "_" + z;
    }
}
