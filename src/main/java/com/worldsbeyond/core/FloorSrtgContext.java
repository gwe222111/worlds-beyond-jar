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
import java.util.concurrent.TimeUnit;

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
    private static final long IDLE_TIMEOUT_NANOS = TimeUnit.MINUTES.toNanos(5);
    private static final int MAX_OPEN_CONTEXTS = 4;
    private static final long SHUTDOWN_WAIT_MILLIS = 10_000L;
    private static volatile Path saveRoot;

    private final int floor;
    private final long worldSeed;
    private final long seed;
    private final int minY;
    private final int height;
    private final Native nativeLib;
    private final long handle;
    private final AtomicReferenceArray<BlockState> states;
    private volatile FloorSrtgFauna fauna;
    private volatile ThreadLocal<ByteBuffer[]> buffers = new ThreadLocal<>();

    private boolean closing;
    private boolean closed;
    private int activeCalls;
    private volatile long lastAccessNanos = System.nanoTime();

    private record Key(int floor, long worldSeed, long seed, int minY, int height) {}

    private FloorSrtgContext(Key key, Native nativeLib, String definition) {
        this.floor = key.floor();
        this.worldSeed = key.worldSeed();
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
        this.fauna = new FloorSrtgFauna(this);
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
        Key key = new Key(safeFloor, worldSeed, floorSeed, minY, height);
        FloorSrtgContext result = CONTEXTS.compute(key, (k, existing) -> {
            if (existing != null && existing.touchIfOpen()) {
                return existing;
            }
            Native lib = Native.get();
            return new FloorSrtgContext(k, lib, loadOrCreateDefinition(safeFloor, lib));
        });
        evictOverflow(key);
        return result;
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

    /**
     * Keep at most four native worlds open. Evict the least-recently-used
     * contexts first; a handle is closed only between native calls. Its floor
     * profile remains saved and is reopened deterministically when needed.
     */
    private static void evictOverflow(Key keepOpen) {
        if (CONTEXTS.size() <= MAX_OPEN_CONTEXTS) {
            return;
        }
        java.util.List<Map.Entry<Key, FloorSrtgContext>> oldest =
            new java.util.ArrayList<>(CONTEXTS.entrySet());
        oldest.sort(java.util.Comparator.comparingLong(entry ->
            entry.getValue().lastAccessNanos));
        for (Map.Entry<Key, FloorSrtgContext> entry : oldest) {
            if (CONTEXTS.size() <= MAX_OPEN_CONTEXTS) {
                break;
            }
            if (entry.getKey().equals(keepOpen)) {
                continue;
            }
            FloorSrtgContext context = entry.getValue();
            if (context.closeIfIdle(Long.MAX_VALUE)) {
                CONTEXTS.remove(entry.getKey(), context);
                LOGGER.debug("Evicted idle native SRTG context for floor {}", context.floor);
            }
        }
    }

    /**
     * Close contexts that have not been used for five minutes. A native handle
     * is closed only while no thread is using it; a later access transparently
     * opens the same floor profile again from its persisted JSON.
     */
    public static void closeIdle() {
        long cutoff = System.nanoTime() - IDLE_TIMEOUT_NANOS;
        for (Map.Entry<Key, FloorSrtgContext> entry : CONTEXTS.entrySet()) {
            FloorSrtgContext context = entry.getValue();
            if (context.closeIfIdle(cutoff)) {
                CONTEXTS.remove(entry.getKey(), context);
            }
        }
    }

    /** Close every independent native handle after its server stops. */
    public static void closeAll() {
        for (Map.Entry<Key, FloorSrtgContext> entry : CONTEXTS.entrySet()) {
            entry.getValue().closeAtShutdown();
            CONTEXTS.remove(entry.getKey(), entry.getValue());
        }
        saveRoot = null;
    }

    private synchronized boolean touchIfOpen() {
        if (closing || closed) {
            return false;
        }
        lastAccessNanos = System.nanoTime();
        return true;
    }

    private synchronized boolean beginUse() {
        if (closing || closed) {
            return false;
        }
        activeCalls++;
        lastAccessNanos = System.nanoTime();
        return true;
    }

    private synchronized void endUse() {
        activeCalls--;
        lastAccessNanos = System.nanoTime();
        if (activeCalls == 0) {
            notifyAll();
        }
    }

    /** True when a biome source's previously bound native context was evicted. */
    public synchronized boolean isClosed() {
        return closing || closed;
    }

    private synchronized boolean closeIfIdle(long cutoffNanos) {
        if (closed) {
            return true;
        }
        if (closing || activeCalls != 0 || lastAccessNanos > cutoffNanos) {
            return false;
        }
        closing = true;
        nativeLib.close(handle);
        releaseCaches();
        closed = true;
        closing = false;
        return true;
    }

    private void closeAtShutdown() {
        long deadline = System.currentTimeMillis() + SHUTDOWN_WAIT_MILLIS;
        synchronized (this) {
            if (closed) {
                return;
            }
            closing = true;
            while (activeCalls > 0 && System.currentTimeMillis() < deadline) {
                try {
                    wait(25L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            if (activeCalls > 0) {
                closing = false;
                LOGGER.warn("Leaving SRTG native handle open for floor {} because generation is still active", floor);
                return;
            }
            nativeLib.close(handle);
            releaseCaches();
            closed = true;
            closing = false;
        }
    }

    /** Drop direct per-thread buffers and fauna caches once the native handle is gone. */
    private void releaseCaches() {
        buffers = null;
        fauna = null;
        for (int i = 0; i < states.length(); i++) {
            states.set(i, null);
        }
    }

    public int floor() { return floor; }
    public long worldSeed() { return worldSeed; }
    public long seed() { return seed; }
    public int minY() { return minY; }
    public int height() { return height; }

    /** One generated chunk; its state buffer is valid until this thread asks for another chunk. */
    public Chunk chunk(int chunkX, int chunkZ) {
        if (!beginUse()) {
            return get(worldSeed, floor, minY, height).chunk(chunkX, chunkZ);
        }
        try {
        ThreadLocal<ByteBuffer[]> bufferStore = buffers;
        ByteBuffer[] local = bufferStore.get();
        int required = height * 256 * Integer.BYTES;
        if (local == null || local[0].capacity() < required) {
            local = new ByteBuffer[] {
                ByteBuffer.allocateDirect(required).order(ByteOrder.nativeOrder()),
                ByteBuffer.allocateDirect(16)
            };
            bufferStore.set(local);
        }
        local[0].clear();
        local[1].clear();
        int top = nativeLib.chunk(handle, chunkX, chunkZ, local[0], local[1]);
        if (top == Native.FAILED) {
            throw new IllegalStateException("SRTG failed on floor " + floor + " chunk "
                + chunkX + ", " + chunkZ + ": " + nativeLib.lastError());
        }
        return new Chunk(local[0], top);
        } finally {
            endUse();
        }
    }

    /** Biomes in 4×4×4 quart cells, from the dimension's minimum Y upward. */
    public byte[] biomes3d(int chunkX, int chunkZ) {
        if (!beginUse()) {
            return get(worldSeed, floor, minY, height).biomes3d(chunkX, chunkZ);
        }
        try {
        int length = (height / 4) * 16;
        ByteBuffer output = Native.buffer(length);
        int written = nativeLib.biomes3d(handle, chunkX, chunkZ, output);
        if (written == Native.FAILED) {
            throw new IllegalStateException("SRTG failed to create biomes for floor " + floor
                + " chunk " + chunkX + ", " + chunkZ + ": " + nativeLib.lastError());
        }
        return Native.bytes(output, length);
        } finally {
            endUse();
        }
    }

    /** Height above terrain, or above water when wet is true. */
    public int ground(int x, int z, boolean wet) {
        if (!beginUse()) {
            return get(worldSeed, floor, minY, height).ground(x, z, wet);
        }
        try {
        int[] water = new int[1];
        int ground = nativeLib.ground(handle, x, z, water);
        if (ground == Native.FAILED) {
            return minY + 64;
        }
        return wet ? Math.max(ground, water[0]) : ground;
        } finally {
            endUse();
        }
    }

    /** The context's continent-specific animal spawn catalog. */
    public FloorSrtgFauna fauna() {
        if (isClosed()) {
            return get(worldSeed, floor, minY, height).fauna();
        }
        FloorSrtgFauna current = fauna;
        if (current == null) {
            synchronized (this) {
                current = fauna;
                if (current == null && !closed && !closing) {
                    current = new FloorSrtgFauna(this);
                    fauna = current;
                }
            }
        }
        return current != null ? current : get(worldSeed, floor, minY, height).fauna();
    }

    /** Native SRTG fauna spawn list at a block column, encoded as JSON. */
    public String fauna(int x, int z) {
        if (!beginUse()) {
            return get(worldSeed, floor, minY, height).fauna(x, z);
        }
        try {
            return nativeLib.fauna(handle, x, z);
        } finally {
            endUse();
        }
    }

    /** Per-chunk structure block-entity and entity marks, encoded as the native generator's JSON. */
    public String marks(int chunkX, int chunkZ) {
        if (!beginUse()) {
            return get(worldSeed, floor, minY, height).marks(chunkX, chunkZ);
        }
        try {
            return nativeLib.marks(handle, chunkX, chunkZ);
        } finally {
            endUse();
        }
    }

    /** Native generator's suggested spawn position (x, y, z). */
    public int[] spawn() {
        if (!beginUse()) {
            return get(worldSeed, floor, minY, height).spawn();
        }
        try {
            return nativeLib.spawn(handle);
        } finally {
            endUse();
        }
    }

    /** Resolve an SRTG block-state index into this Minecraft runtime. */
    public BlockState state(int index) {
        if (!beginUse()) {
            return get(worldSeed, floor, minY, height).state(index);
        }
        try {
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
        } finally {
            endUse();
        }
    }

    public record Chunk(ByteBuffer states, int top) {
        public int state(int index) {
            return states.getInt(index << 2);
        }
    }
}
