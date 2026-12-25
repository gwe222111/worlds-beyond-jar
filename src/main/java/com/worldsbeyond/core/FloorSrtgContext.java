package com.worldsbeyond.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.terraintool.world.ContinentsSettings;
import dev.terraintool.world.Native;
import dev.terraintool.world.Substitutes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * An isolated SRTG native world for one Worlds Beyond floor.
 *
 * SRTG's native library opens independent worlds by handle. This class uses
 * those handles directly instead of SRTG's single process-wide TerrainWorld
 * cache, so simultaneous floor dimensions do not overwrite one another.
 */
public final class FloorSrtgContext {
    private static final Logger LOGGER = LoggerFactory.getLogger("worldsbeyond");
    private static final Map<Key, FloorSrtgContext> CONTEXTS = new ConcurrentHashMap<>();
    private static final Object DEFINITION_LOCK = new Object();
    private static volatile Path saveRoot;

    private final int floor;
    private final long seed;
    private final int minY;
    private final int height;
    private final Native nativeLib;
    private final long handle;
    private final AtomicReferenceArray<BlockState> states;
    private final ThreadLocal<ByteBuffer[]> buffers = new ThreadLocal<>();

    private record Key(int floor, long seed, int minY, int height) {}

    private FloorSrtgContext(Key key, Native nativeLib, String definition) {
        this.floor = key.floor();
        this.seed = key.seed();
        this.minY = key.minY();
        this.height = key.height();
        this.nativeLib = nativeLib;
        this.handle = nativeLib.open(definition, seed, minY, height);
        if (handle == 0L) {
            throw new IllegalStateException("SRTG не смог открыть генератор этажа " + floor
                + ": " + nativeLib.lastError());
        }
        this.states = new AtomicReferenceArray<>(nativeLib.stateCount());
        LOGGER.info("Opened isolated SRTG context for floor {} (seed {}, Y {}..{})",
            floor, seed, minY, minY + height);
    }

    /** Set before dimensions load; definitions are kept separately for every floor in the save. */
    public static void openForSave(Path worldRoot) {
        saveRoot = worldRoot;
    }

    /** Returns the stable native context for this floor and world seed. */
    public static FloorSrtgContext get(long worldSeed, int floor, int minY, int height) {
        int safeFloor = Math.max(1, Math.min(100, floor));
        long floorSeed = FloorTerrainProfiles.seedForFloor(worldSeed, safeFloor);
        Key key = new Key(safeFloor, floorSeed, minY, height);
        return CONTEXTS.computeIfAbsent(key, k -> {
            Native lib = Native.get();
            return new FloorSrtgContext(k, lib, loadOrCreateDefinition(safeFloor, lib));
        });
    }

    private static String loadOrCreateDefinition(int floor, Native lib) {
        Path root = saveRoot;
        if (root == null) {
            return createDefinition(floor, lib);
        }
        Path file = root.resolve("worldsbeyond").resolve("terrain").resolve("floor_" + floor + ".json");
        synchronized (DEFINITION_LOCK) {
            try {
                if (Files.exists(file)) {
                    String saved = Files.readString(file, StandardCharsets.UTF_8);
                    JsonObject parsed = JsonParser.parseString(saved).getAsJsonObject();
                    if (parsed.size() == 0) {
                        throw new IllegalStateException("Сохранённый профиль SRTG пуст: " + file);
                    }
                    return saved;
                }

                String definition = createDefinition(floor, lib);
                Files.createDirectories(file.getParent());
                Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
                Files.writeString(temporary, definition, StandardCharsets.UTF_8);
                try {
                    Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
                }
                return definition;
            } catch (IOException e) {
                throw new IllegalStateException("Не удалось сохранить профиль генерации этажа "
                    + floor + " (" + file + ")", e);
            }
        }
    }

    private static String createDefinition(int floor, Native lib) {
        Map<String, Double> weights = FloorTerrainProfiles.weightsForFloor(floor);
        ContinentsSettings settings = new ContinentsSettings(
            Optional.empty(), Optional.empty(), weights);
        String customized = settings.apply(lib.builtinWorld());
        return ContinentsSettings.forNewWorld(customized);
    }

    /** Close every independent native handle after its server stops. */
    public static void closeAll() {
        CONTEXTS.values().forEach(FloorSrtgContext::close);
        CONTEXTS.clear();
        saveRoot = null;
    }

    private void close() {
        nativeLib.close(handle);
    }

    public int floor() { return floor; }
    public long seed() { return seed; }
    public int minY() { return minY; }
    public int height() { return height; }

    /** One generated chunk; its state buffer is valid until this thread asks for another chunk. */
    public Chunk chunk(int chunkX, int chunkZ) {
        ByteBuffer[] local = buffers.get();
        int required = height * 256 * Integer.BYTES;
        if (local == null || local[0].capacity() < required) {
            local = new ByteBuffer[] {
                ByteBuffer.allocateDirect(required).order(ByteOrder.nativeOrder()),
                ByteBuffer.allocateDirect(16)
            };
            buffers.set(local);
        }
        local[0].clear();
        local[1].clear();
        int top = nativeLib.chunk(handle, chunkX, chunkZ, local[0], local[1]);
        if (top == Native.FAILED) {
            throw new IllegalStateException("SRTG failed on floor " + floor + " chunk "
                + chunkX + ", " + chunkZ + ": " + nativeLib.lastError());
        }
        return new Chunk(local[0], top);
    }

    /** Biomes in 4×4×4 quart cells, from the dimension's minimum Y upward. */
    public byte[] biomes3d(int chunkX, int chunkZ) {
        int length = (height / 4) * 16;
        ByteBuffer output = Native.buffer(length);
        int written = nativeLib.biomes3d(handle, chunkX, chunkZ, output);
        if (written == Native.FAILED) {
            throw new IllegalStateException("SRTG failed to create biomes for floor " + floor
                + " chunk " + chunkX + ", " + chunkZ + ": " + nativeLib.lastError());
        }
        return Native.bytes(output, length);
    }

    /** Height above terrain, or above water when wet is true. */
    public int ground(int x, int z, boolean wet) {
        int[] water = new int[1];
        int ground = nativeLib.ground(handle, x, z, water);
        if (ground == Native.FAILED) {
            return minY + 64;
        }
        return wet ? Math.max(ground, water[0]) : ground;
    }

    /** Per-chunk structure block-entity and entity marks, encoded as the native generator's JSON. */
    public String marks(int chunkX, int chunkZ) {
        return nativeLib.marks(handle, chunkX, chunkZ);
    }

    /** Native generator's suggested spawn position (x, y, z). */
    public int[] spawn() {
        return nativeLib.spawn(handle);
    }

    /** Resolve an SRTG block-state index into this Minecraft runtime. */
    public BlockState state(int index) {
        if (index < 0 || index >= states.length()) {
            return Blocks.STONE.defaultBlockState();
        }
        BlockState cached = states.get(index);
        if (cached != null) {
            return cached;
        }
        BlockState parsed;
        try {
            parsed = Substitutes.parse(nativeLib.stateString(index), false);
        } catch (CommandSyntaxException | RuntimeException e) {
            LOGGER.warn("Unknown SRTG block state on floor {}: {}", floor, e.getMessage());
            parsed = Blocks.STONE.defaultBlockState();
        }
        states.compareAndSet(index, null, parsed);
        return states.get(index);
    }

    public record Chunk(ByteBuffer states, int top) {
        public int state(int index) {
            return states.getInt(index << 2);
        }
    }
}
