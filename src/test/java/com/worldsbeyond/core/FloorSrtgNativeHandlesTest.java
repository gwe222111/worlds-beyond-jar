package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.terraintool.platform.Platform;
import dev.terraintool.world.ContinentsSettings;
import dev.terraintool.world.Native;
import dev.terraintool.world.BlockyTerrain;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Exercises the native SRTG API used by FloorSrtgContext without starting a
 * complete Minecraft server. Two different floor generators must remain
 * independent when chunks are generated in alternating order.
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
        Platform.set(null);
    }

    @Test
    void nativeHandlesStayIndependentWhenFloorsAreGeneratedAlternately() {
        Native nativeLib = Native.get();
        long worldSeed = 0x574F524C445342L;
        long seedOne = FloorTerrainProfiles.seedForFloor(worldSeed, 1);
        long seedTwo = FloorTerrainProfiles.seedForFloor(worldSeed, 11);

        String definitionOne = definition(nativeLib, 1);
        String definitionTwo = definition(nativeLib, 11);

        long floorOne = nativeLib.open(definitionOne, seedOne, -64, 1088);
        assertNotEquals(0L, floorOne, nativeLib.lastError());

        long floorTwo = 0L;
        try {
            floorTwo = nativeLib.open(definitionTwo, seedTwo, -64, 1088);
            assertNotEquals(0L, floorTwo, nativeLib.lastError());
            assertNotEquals(floorOne, floorTwo, "each floor must own a distinct native handle");

            int bufferSize = 1088 * 256 * Integer.BYTES;
            ByteBuffer floorOneStates = Native.buffer(bufferSize);
            ByteBuffer floorOneBiomes = Native.buffer(16);
            ByteBuffer floorTwoStates = Native.buffer(bufferSize);
            ByteBuffer floorTwoBiomes = Native.buffer(16);

            int firstTop = nativeLib.chunk(floorOne, 0, 0, floorOneStates, floorOneBiomes);
            assertNotEquals(Native.FAILED, firstTop, nativeLib.lastError());
            byte[] firstResult = Native.bytes(floorOneStates, bufferSize);

            int secondTop = nativeLib.chunk(floorTwo, 0, 0, floorTwoStates, floorTwoBiomes);
            assertNotEquals(Native.FAILED, secondTop, nativeLib.lastError());

            int repeatedTop = nativeLib.chunk(floorOne, 0, 0, floorOneStates, floorOneBiomes);
            assertNotEquals(Native.FAILED, repeatedTop, nativeLib.lastError());
            assertEquals(firstTop, repeatedTop,
                "generating another floor must not change the first floor's output");
            assertArrayEquals(firstResult, Native.bytes(floorOneStates, bufferSize),
                "the first floor's block data must remain deterministic after switching handles");
        } finally {
            if (floorTwo != 0L) {
                nativeLib.close(floorTwo);
            }
            nativeLib.close(floorOne);
        }
    }

    private static String definition(Native nativeLib, int floor) {
        ContinentsSettings settings = new ContinentsSettings(
            Optional.empty(), Optional.empty(), FloorTerrainProfiles.weightsForFloor(floor));
        return ContinentsSettings.forNewWorld(settings.apply(nativeLib.builtinWorld()));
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
