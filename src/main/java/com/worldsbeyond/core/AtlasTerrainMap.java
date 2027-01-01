package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/** Server-side terrain sampling and per-player discovery for the continuous-world Explorer Atlas. */
public final class AtlasTerrainMap {
    public static final int SIZE = 33;
    public static final int CELLS = SIZE * SIZE;
    public static final int BLOCKS_PER_CELL = 62;
    private static final String ROOT = "WorldsBeyondAtlas";
    private static final String EXPLORED = "ExploredTerrain";
    private static final String TERRAIN = "TerrainCells";

    public record Snapshot(byte[] biomes, byte[] heights) {}

    private AtlasTerrainMap() {}

    public static Snapshot empty() {
        return new Snapshot(new byte[CELLS], new byte[CELLS]);
    }

    /** Called periodically while a player explores the normal infinite world. */
    public static void discoverAroundPlayer(ServerPlayer player, ServerLevel level) {
        CompoundTag atlas = getAtlasData(player);
        CompoundTag explored = atlas.getCompound(EXPLORED);
        CompoundTag terrain = atlas.getCompound(TERRAIN);
        String dimension = level.dimension().location().toString();
        CompoundTag dimensionExplored = dimensionExplored(explored, terrain, dimension);
        revealLoadedCells(level, (int) Math.floor(player.getX()),
            (int) Math.floor(player.getZ()), dimension, dimensionExplored, terrain);
        explored.put(dimension, dimensionExplored);
        atlas.put(EXPLORED, explored);
        atlas.put(TERRAIN, terrain);
        player.getPersistentData().put(ROOT, atlas);
    }

    public static Snapshot sample(ServerPlayer player, ServerLevel level,
                                  int centerX, int centerZ, boolean revealNearby) {
        CompoundTag atlas = getAtlasData(player);
        CompoundTag explored = atlas.getCompound(EXPLORED);
        CompoundTag terrain = atlas.getCompound(TERRAIN);
        String dimension = level.dimension().location().toString();
        CompoundTag dimensionExplored = dimensionExplored(explored, terrain, dimension);

        if (revealNearby) {
            revealLoadedCells(level, centerX, centerZ, dimension, dimensionExplored, terrain);
        }

        byte[] biomes = new byte[CELLS];
        byte[] heights = new byte[CELLS];
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                int worldX = centerX + (column - SIZE / 2) * BLOCKS_PER_CELL;
                int worldZ = centerZ + (row - SIZE / 2) * BLOCKS_PER_CELL;
                String cellKeyValue = cellKey(Math.floorDiv(worldX, BLOCKS_PER_CELL), Math.floorDiv(worldZ, BLOCKS_PER_CELL));
                String key = dimension + "/" + cellKeyValue;
                if (!dimensionExplored.getBoolean(cellKeyValue)) continue;

                CompoundTag cell = terrain.getCompound(key);
                if (!terrain.contains(key, 10)) {
                    BlockPos probe = new BlockPos(worldX, level.getMinBuildHeight(), worldZ);
                    if (!level.getChunkSource().hasChunk(probe.getX() >> 4, probe.getZ() >> 4)) continue;
                    cell = sampleCell(level, worldX, worldZ);
                    terrain.put(key, cell);
                }
                biomes[row * SIZE + column] = (byte) cell.getInt("Biome");
                heights[row * SIZE + column] = (byte) cell.getInt("Height");
            }
        }

        explored.put(dimension, dimensionExplored);
        atlas.put(EXPLORED, explored);
        atlas.put(TERRAIN, terrain);
        player.getPersistentData().put(ROOT, atlas);
        return new Snapshot(biomes, heights);
    }

    /** Percentage of the current atlas viewport already explored by this player. */
    public static int exploredPercent(ServerPlayer player, ServerLevel level, int centerX, int centerZ) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT, 10)) return 0;
        CompoundTag atlas = data.getCompound(ROOT);
        CompoundTag explored = atlas.getCompound(EXPLORED);
        CompoundTag terrain = atlas.getCompound(TERRAIN);
        String dimension = level.dimension().location().toString();
        CompoundTag dimensionExplored = dimensionExplored(explored, terrain, dimension);
        explored.put(dimension, dimensionExplored);
        atlas.put(EXPLORED, explored);
        atlas.put(TERRAIN, terrain);
        data.put(ROOT, atlas);
        int discovered = 0;
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                int worldX = centerX + (column - SIZE / 2) * BLOCKS_PER_CELL;
                int worldZ = centerZ + (row - SIZE / 2) * BLOCKS_PER_CELL;
                if (dimensionExplored.getBoolean(cellKey(
                    Math.floorDiv(worldX, BLOCKS_PER_CELL),
                    Math.floorDiv(worldZ, BLOCKS_PER_CELL)))) discovered++;
            }
        }
        return Math.round(discovered * 100.0F / CELLS);
    }

    /** Preserve the old first-world map reveal data when migrating a floor-era save. */
    private static CompoundTag dimensionExplored(CompoundTag explored, CompoundTag terrain, String dimension) {
        if (dimension.equals("minecraft:overworld") && !explored.contains(dimension)
            && explored.contains("floor_1", 10)) {
            CompoundTag legacy = explored.getCompound("floor_1");
            CompoundTag migrated = legacy.copy();
            for (String key : terrain.getAllKeys()) {
                if (!key.contains("/")) {
                    CompoundTag cell = terrain.getCompound(key);
                    terrain.put(dimension + "/" + key, cell.copy());
                }
            }
            explored.put(dimension, migrated);
            return migrated;
        }
        return explored.getCompound(dimension);
    }

    private static CompoundTag getAtlasData(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT, 10)) data.put(ROOT, new CompoundTag());
        return data.getCompound(ROOT);
    }

    private static void revealLoadedCells(ServerLevel level, int centerX, int centerZ,
                                          String dimension, CompoundTag dimensionExplored, CompoundTag terrain) {
        int cellX = Math.floorDiv(centerX, BLOCKS_PER_CELL);
        int cellZ = Math.floorDiv(centerZ, BLOCKS_PER_CELL);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = (cellX + dx) * BLOCKS_PER_CELL + BLOCKS_PER_CELL / 2;
                int z = (cellZ + dz) * BLOCKS_PER_CELL + BLOCKS_PER_CELL / 2;
                BlockPos probe = new BlockPos(x, level.getMinBuildHeight(), z);
                // Only reveal chunks already loaded through ordinary player exploration.
                if (!level.getChunkSource().hasChunk(probe.getX() >> 4, probe.getZ() >> 4)) continue;
                String cell = cellKey(cellX + dx, cellZ + dz);
                String key = dimension + "/" + cell;
                dimensionExplored.putBoolean(cell, true);
                if (!terrain.contains(key, 10)) terrain.put(key, sampleCell(level, x, z));
            }
        }
    }

    private static CompoundTag sampleCell(ServerLevel level, int x, int z) {
        int surfaceY = level.getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos surface = new BlockPos(x, surfaceY - 1, z);
        var holder = level.getBiome(surface);
        Biome biome = holder.value();
        int range = Math.max(1, level.getMaxBuildHeight() - level.getMinBuildHeight());
        int normalized = (int) (((long) (surfaceY - level.getMinBuildHeight()) * 255L) / range);
        CompoundTag cell = new CompoundTag();
        cell.putInt("Biome", classify(holder, biome));
        cell.putInt("Height", Math.max(0, Math.min(255, normalized)));
        return cell;
    }

    private static int classify(net.minecraft.core.Holder<Biome> holder, Biome biome) {
        if (holder.is(BiomeTags.IS_OCEAN)) return 1;
        if (holder.is(BiomeTags.IS_RIVER)) return 2;
        if (biome.getBaseTemperature() <= 0.15F) return 6;
        if (biome.getBaseTemperature() >= 1.15F) return 5;
        if (biome.getBaseTemperature() >= 0.85F) return 4;
        if (biome.getBaseTemperature() >= 0.45F) return 3;
        return 9;
    }

    private static String cellKey(int x, int z) {
        return x + "_" + z;
    }
}
