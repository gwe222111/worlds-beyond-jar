package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.terraintool.platform.Platform;
import dev.terraintool.world.BlockyTerrain;
import dev.terraintool.world.Native;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Exercises the actual Worlds Beyond floor context against SRTG's native
 * library, without starting a complete Minecraft server.
 */
class FloorSrtgNativeHandlesTest {
    private static Path gameDirectory;

    @BeforeAll
    static void installHeadlessPlatform() throws Exception {
        gameDirectory = Files.createTempDirectory("worldsbeyond-srtg-test");
        Platform.set(new HeadlessPlatform(gameDirectory));
    }

    @AfterAll
    static void clearHeadlessPlatform() {
        FloorSrtgContext.closeAll();
        Platform.set(null);
    }

    @Test
    void floorContextsPersistSeparateProfilesAndStayDeterministic() throws Exception {
        long worldSeed = 0x574F524C445342L;
        FloorSrtgContext.openForSave(gameDirectory);

        int chunkBufferSize = 1088 * 256 * Integer.BYTES;
        int firstChunkTop;
        byte[] firstBlocks;
        byte[] firstBiomes;
        FloorSrtgContext floorOne = FloorSrtgContext.get(worldSeed, 1, -64, 1088);
        FloorSrtgContext floorEleven = FloorSrtgContext.get(worldSeed, 11, -64, 1088);
        try {
            assertNotSame(floorOne, floorEleven);
            assertNotEquals(floorOne.seed(), floorEleven.seed(),
                "each floor must receive a stable independent seed");
            assertSame(floorOne, FloorSrtgContext.get(worldSeed, 1, -64, 1088),
                "a floor must reuse its open context instead of opening another native handle");

            Path terrainFolder = gameDirectory.resolve("worldsbeyond").resolve("terrain");
            assertTrue(Files.isRegularFile(terrainFolder.resolve("floor_1.json")));
            assertTrue(Files.isRegularFile(terrainFolder.resolve("floor_11.json")));

            FloorSrtgContext.Chunk firstChunk = floorOne.chunk(0, 0);
            firstChunkTop = firstChunk.top();
            firstBlocks = Native.bytes(firstChunk.states(), chunkBufferSize);
            firstBiomes = floorOne.biomes3d(0, 0);

            FloorSrtgContext.Chunk otherFloorChunk = floorEleven.chunk(0, 0);
            assertNotEquals(Native.FAILED, otherFloorChunk.top());

            FloorSrtgContext.Chunk repeatedChunk = floorOne.chunk(0, 0);
            assertEquals(firstChunkTop, repeatedChunk.top(),
                "generating another floor must not change the first floor's height data");
            assertArrayEquals(firstBlocks, Native.bytes(repeatedChunk.states(), chunkBufferSize),
                "the first floor's terrain must remain deterministic after switching contexts");
            assertArrayEquals(firstBiomes, floorOne.biomes3d(0, 0),
                "the first floor's biome data must remain independent after switching contexts");

            // Open more than the four-handle budget. The least recently used
            // floor (11) should be evicted, while the newest floor remains open.
            FloorSrtgContext.Chunk floorElevenChunk = floorEleven.chunk(0, 0);
            int floorElevenTop = floorElevenChunk.top();
            byte[] floorElevenBlocks =
                Native.bytes(floorElevenChunk.states(), chunkBufferSize);
            byte[] floorElevenBiomes = floorEleven.biomes3d(0, 0);
            for (int floor : new int[] {2, 3, 4, 5}) {
                FloorSrtgContext.get(worldSeed, floor, -64, 1088);
            }
            assertTrue(floorEleven.isClosed(),
                "the least recently used handle should be evicted at the open-context limit");
            FloorSrtgContext reopenedEleven =
                FloorSrtgContext.get(worldSeed, 11, -64, 1088);
            assertNotSame(floorEleven, reopenedEleven);
            FloorSrtgContext.Chunk reopenedElevenChunk = reopenedEleven.chunk(0, 0);
            assertEquals(floorElevenTop, reopenedElevenChunk.top());
            assertArrayEquals(floorElevenBlocks,
                Native.bytes(reopenedElevenChunk.states(), chunkBufferSize));
            assertArrayEquals(floorElevenBiomes, reopenedEleven.biomes3d(0, 0));
        } finally {
            FloorSrtgContext.closeAll();
        }

        assertTrue(floorOne.isClosed());
        assertTrue(floorEleven.isClosed());

        // Simulate reopening the save after a server restart. The stored JSON
        // profiles must reproduce the same terrain without borrowing the other floor's data.
        FloorSrtgContext.openForSave(gameDirectory);
        FloorSrtgContext reopenedFloorOne =
            FloorSrtgContext.get(worldSeed, 1, -64, 1088);
        try {
            FloorSrtgContext.Chunk reopenedChunk = reopenedFloorOne.chunk(0, 0);
            assertEquals(firstChunkTop, reopenedChunk.top());
            assertArrayEquals(firstBlocks,
                Native.bytes(reopenedChunk.states(), chunkBufferSize));
            assertArrayEquals(firstBiomes, reopenedFloorOne.biomes3d(0, 0));
        } finally {
            FloorSrtgContext.closeAll();
        }
    }

    private static final class HeadlessPlatform extends Platform {
        private final Path directory;

        private HeadlessPlatform(Path directory) {
            this.directory = directory;
        }

        @Override public Path gameDir() { return directory; }
        @Override public Path configDir() { return directory.resolve("config"); }
        @Override public boolean isModLoaded(String id) { return false; }
        @Override public String loader() { return "forge-test"; }
        @Override public void flammable(Block block, int igniteOdds, int burnOdds) {}
        @Override public void sendBlockyTerrain(ServerPlayer player, BlockyTerrain message) {}
        @Override public void attributes(EntityType<? extends LivingEntity> type,
                Supplier<AttributeSupplier.Builder> attributes) {}
        @Override public <T extends Mob> void spawnPlacement(EntityType<T> type,
                SpawnPlacements.Type placement, Heightmap.Types heightmap,
                SpawnPlacements.SpawnPredicate<T> predicate) {}
    }
}
