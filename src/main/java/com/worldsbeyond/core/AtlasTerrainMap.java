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
        CompoundTag dimensionExplored = explored.getCompound(dimension);
        revealLoadedCells(level, (int) Math.floor(player.getX()),
            (int) Math.floor(player.getZ()), dimensionExplored, terrain);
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
        CompoundTag dimensionExplored = explored.getCompound(dimension);

        if (revealNearby) {
            revealLoadedCells(level, centerX, centerZ, dimensionExplored, terrain);
        }

        byte[] biomes = new byte[CELLS];
        byte[] heights = new byte[CELLS];
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                int worldX = centerX + (column - SIZE / 2) * BLOCKS_PER_CELL;
                int worldZ = centerZ + (row - SIZE / 2) * BLOCKS_PER_CELL;
                String key = cellKey(Math.floorDiv(worldX, BLOCKS_PER_CELL),
                    Math.floorDiv(worldZ, BLOCKS_PER_CELL));
                if (!dimensionExplored.getBoolean(key)) continue;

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
        CompoundTag dimensionExplored = data.getCompound(ROOT).getCompound(EXPLORED)
            .getCompound(level.dimension().location().toString());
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

    private static CompoundTag getAtlasData(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT, 10)) data.put(ROOT, new CompoundTag());
        return data.getCompound(ROOT);
    }

    private static void revealLoadedCells(ServerLevel level, int centerX, int centerZ,
                                          CompoundTag dimensionExplored, CompoundTag terrain) {
        int cellX = Math.floorDiv(centerX, BLOCKS_PER_CELL);
        int cellZ = Math.floorDiv(centerZ, BLOCKS_PER_CELL);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = (cellX + dx) * BLOCKS_PER_CELL + BLOCKS_PER_CELL / 2;
                int z = (cellZ + dz) * BLOCKS_PER_CELL + BLOCKS_PER_CELL / 2;
                BlockPos probe = new BlockPos(x, level.getMinBuildHeight(), z);
                // Only reveal chunks already loaded through ordinary player exploration.
                if (!level.getChunkSource().hasChunk(probe.getX() >> 4, probe.getZ() >> 4)) continue;
                String key = cellKey(cellX + dx, cellZ + dz);
                dimensionExplored.putBoolean(key, true);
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

    /** Percentage of the floor's 33x33 atlas cells that this player has explored. */
    public static int exploredPercent(ServerPlayer player, ServerLevel level, int floor) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT, 10)) return 0;
        CompoundTag atlas = data.getCompound(ROOT);
        CompoundTag explored = atlas.getCompound(EXPLORED);
        CompoundTag floorExplored = explored.getCompound("floor_" + floor);
        BlockPos center = level.getSharedSpawnPos();
        int startX = center.getX() + FloorBounds.MIN_OFFSET;
        int startZ = center.getZ() + FloorBounds.MIN_OFFSET;
        int discovered = 0;
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                int worldX = startX + column * BLOCKS_PER_CELL + BLOCKS_PER_CELL / 2;
                int worldZ = startZ + row * BLOCKS_PER_CELL + BLOCKS_PER_CELL / 2;
                if (floorExplored.getBoolean(cellKey(
                    Math.floorDiv(worldX, BLOCKS_PER_CELL),
                    Math.floorDiv(worldZ, BLOCKS_PER_CELL)))) {
                    discovered++;
                }
            }
        }
        return Math.round(discovered * 100.0F / CELLS);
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
