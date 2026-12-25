package com.worldsbeyond.core;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.terraintool.world.SeededRandomState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.biome.Climate;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Stream;

/**
 * A floor-specific SRTG chunk generator. It deliberately does not call SRTG's
 * global TerrainWorld singleton: each floor owns a separate native handle and
 * its own persisted continent definition.
 *
 * The native SRTG terrain already contains its landforms, water, vegetation,
 * caves and SRTG structures. Vanilla feature/structure decoration is disabled
 * here to prevent a second tree/structure pass over that terrain.
 */
public final class FloorSrtgChunkGenerator extends ChunkGenerator {
    public static final Codec<FloorSrtgChunkGenerator> CODEC = RecordCodecBuilder.create(i ->
        i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource),
            Codec.INT.fieldOf("floor").forGetter(generator -> generator.floor)
        ).apply(i, i.stable(FloorSrtgChunkGenerator::new))
    );

    private static final int MIN_Y = -64;
    private static final int HEIGHT = 1088;
    private static final int SEA_LEVEL = 63;
    private static final EnumSet<Heightmap.Types> HEIGHTMAPS = EnumSet.of(
        Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG);

    private final int floor;
    private final FloorSrtgBiomeSource floorBiomeSource;

    public FloorSrtgChunkGenerator(BiomeSource biomeSource, int floor) {
        super(biomeSource);
        if (!(biomeSource instanceof FloorSrtgBiomeSource source)) {
            throw new IllegalArgumentException("Worlds Beyond SRTG generator requires FloorSrtgBiomeSource");
        }
        this.floor = Math.max(1, Math.min(100, floor));
        if (source.floor() != this.floor) {
            throw new IllegalArgumentException("Chunk generator floor " + this.floor
                + " does not match biome source floor " + source.floor());
        }
        this.floorBiomeSource = source;
    }

    public static void register() {
        net.minecraft.core.Registry.register(
            net.minecraft.core.registries.BuiltInRegistries.CHUNK_GENERATOR,
            new net.minecraft.resources.ResourceLocation(WorldsBeyond.MOD_ID, "floor_srtg"), CODEC);
        net.minecraft.core.Registry.register(
            net.minecraft.core.registries.BuiltInRegistries.BIOME_SOURCE,
            new net.minecraft.resources.ResourceLocation(WorldsBeyond.MOD_ID, "floor_srtg"), FloorSrtgBiomeSource.CODEC);
    }

    private FloorSrtgContext context(RandomState random, LevelHeightAccessor level) {
        FloorSrtgContext result = FloorSrtgContext.get(
            SeededRandomState.of(random), floor, level.getMinBuildHeight(), level.getHeight());
        floorBiomeSource.bind(result);
        return result;
    }

    private FloorSrtgContext context(RandomState random) {
        FloorSrtgContext result = FloorSrtgContext.get(
            SeededRandomState.of(random), floor, MIN_Y, HEIGHT);
        floorBiomeSource.bind(result);
        return result;
    }

    /** The SRTG server mixin also asks this for the generator's natural spawn continent. */
    public ChunkPos getOrigin(RandomState random) {
        int[] spawn = context(random).spawn();
        return spawn == null ? ChunkPos.ZERO : new ChunkPos(spawn[0] >> 4, spawn[2] >> 4);
    }

    public static void prepareSpawn(ServerLevel level, int floor) {
        FloorSrtgContext context = FloorSrtgContext.get(
            level.getSeed(), floor, level.getMinBuildHeight(), level.getHeight());
        int[] spawn = context.spawn();
        if (spawn != null) {
            level.setDefaultSpawnPos(new BlockPos(spawn[0], spawn[1], spawn[2]), 0.0F);
        }
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        return ChunkGeneratorStructureState.createForFlat(random, seed, biomeSource, Stream.empty());
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(Executor executor, RandomState random, Blender blender,
            StructureManager structures, ChunkAccess chunk) {
        FloorSrtgContext world = context(random, chunk);
        byte[] values = world.biomes3d(chunk.getPos().x, chunk.getPos().z);
        int qy0 = world.minY() >> 2;
        int layers = values.length / 16;
        chunk.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
            int layer = Math.max(0, Math.min(layers - 1, qy - qy0));
            int index = layer * 16 + (qz & 3) * 4 + (qx & 3);
            return floorBiomeSource.holder(Byte.toUnsignedInt(values[index]));
        }, random.sampler());
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random,
            StructureManager structures, ChunkAccess chunk) {
        FloorSrtgContext world = context(random, chunk);
        FloorSrtgContext.Chunk data = world.chunk(chunk.getPos().x, chunk.getPos().z);
        int minY = world.minY();
        int top = Math.min(data.top(), minY + world.height());
        LevelChunkSection[] sections = chunk.getSections();
        for (LevelChunkSection section : sections) {
            section.acquire();
        }
        try {
            int x0 = chunk.getPos().getMinBlockX();
            int z0 = chunk.getPos().getMinBlockZ();
            for (int y = minY; y < top; y++) {
                LevelChunkSection section = sections[chunk.getSectionIndex(y)];
                int base = (y - minY) * 256;
                int localY = y & 15;
                for (int index = 0; index < 256; index++) {
                    int stateId = data.state(base + index);
                    BlockState state = world.state(stateId);
                    if (!state.isAir()) {
                        section.setBlockState(index & 15, localY, index >> 4, state, false);
                    }
                }
            }
        } finally {
            for (LevelChunkSection section : sections) {
                section.release();
            }
        }
        Heightmap.primeHeightmaps(chunk, HEIGHTMAPS);
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes,
            StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
    }

    @Override
    public void createStructures(RegistryAccess access, ChunkGeneratorStructureState state,
            StructureManager structures, ChunkAccess chunk, StructureTemplateManager templates) {
    }

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structures, ChunkAccess chunk) {
    }

    @Override
    public Pair<BlockPos, Holder<Structure>> findNearestMapStructure(ServerLevel level,
            HolderSet<Structure> structures, BlockPos pos, int radius, boolean skipKnown) {
        return null;
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
    }

    @Override
    public int getGenDepth() { return HEIGHT; }

    @Override
    public int getSeaLevel() { return SEA_LEVEL; }

    @Override
    public int getMinY() { return MIN_Y; }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) { return SEA_LEVEL + 1; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        boolean wet = type != Heightmap.Types.OCEAN_FLOOR && type != Heightmap.Types.OCEAN_FLOOR_WG;
        return context(random, level).ground(x, z, wet);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        FloorSrtgContext world = context(random, level);
        FloorSrtgContext.Chunk data = world.chunk(x >> 4, z >> 4);
        BlockState[] column = new BlockState[world.height()];
        int index = ((z & 15) << 4) | (x & 15);
        for (int y = 0; y < world.height(); y++) {
            column[y] = y + world.minY() < data.top()
                ? world.state(data.state(y * 256 + index))
                : Blocks.AIR.defaultBlockState();
        }
        return new NoiseColumn(world.minY(), column);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Worlds Beyond SRTG: floor " + floor);
    }
}
