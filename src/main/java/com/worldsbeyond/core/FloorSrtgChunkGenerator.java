package com.worldsbeyond.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.terraintool.world.SeededRandomState;
import dev.terraintool.mixin.ChunkGeneratorAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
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
public class FloorSrtgChunkGenerator extends ChunkGenerator {
    private static final Logger LOGGER = LoggerFactory.getLogger("worldsbeyond");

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
    private static final Map<Block, String> BLOCK_ENTITY_IDS = new ConcurrentHashMap<>();
    private static final Set<String> REFUSED_BLOCK_ENTITIES = Set.of(
        "minecraft:command_block", "minecraft:structure_block", "minecraft:jigsaw",
        "minecraft:mob_spawner", "minecraft:trial_spawner", "minecraft:test_block",
        "minecraft:test_instance_block", "minecraft:end_gateway");
    private static final Set<String> REFUSED_ENTITIES = Set.of(
        "minecraft:command_block_minecart", "minecraft:tnt_minecart", "minecraft:spawner_minecart",
        "minecraft:tnt", "minecraft:end_crystal", "minecraft:wither", "minecraft:ender_dragon",
        "minecraft:lightning_bolt", "minecraft:falling_block", "minecraft:fireball",
        "minecraft:small_fireball", "minecraft:dragon_fireball", "minecraft:wither_skull",
        "minecraft:area_effect_cloud");

    private final int floor;
    private final FloorSrtgBiomeSource floorBiomeSource;
    private volatile FloorSrtgContext activeContext;
    private volatile BitSet[] modFeatures;
    private final Set<PlacedFeature> failedModFeatures = ConcurrentHashMap.newKeySet();

    private static final Set<GenerationStep.Decoration> MOD_FEATURE_STEPS =
        EnumSet.of(
            GenerationStep.Decoration.LAKES,
            GenerationStep.Decoration.LOCAL_MODIFICATIONS,
            GenerationStep.Decoration.UNDERGROUND_STRUCTURES,
            GenerationStep.Decoration.SURFACE_STRUCTURES,
            GenerationStep.Decoration.UNDERGROUND_ORES,
            GenerationStep.Decoration.UNDERGROUND_DECORATION,
            GenerationStep.Decoration.FLUID_SPRINGS,
            GenerationStep.Decoration.VEGETAL_DECORATION
        );
    private static final Set<String> NON_MOD_FEATURE_NAMESPACES =
        Set.of("minecraft", "terraintool", WorldsBeyond.MOD_ID);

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

    private static final DeferredRegister<Codec<? extends ChunkGenerator>> CHUNK_GENERATORS =
        DeferredRegister.create(Registries.CHUNK_GENERATOR, WorldsBeyond.MOD_ID);
    private static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES =
        DeferredRegister.create(Registries.BIOME_SOURCE, WorldsBeyond.MOD_ID);

    private static final RegistryObject<Codec<? extends ChunkGenerator>> FLOOR_SRTG_GENERATOR =
        CHUNK_GENERATORS.register("floor_srtg", () -> CODEC);
    private static final RegistryObject<Codec<? extends BiomeSource>> FLOOR_SRTG_BIOME_SOURCE =
        BIOME_SOURCES.register("floor_srtg", () -> FloorSrtgBiomeSource.CODEC);

    /** Register custom worldgen codecs during Forge's registry lifecycle. */
    public static void register(IEventBus modEventBus) {
        CHUNK_GENERATORS.register(modEventBus);
        BIOME_SOURCES.register(modEventBus);
    }

    private FloorSrtgContext context(RandomState random, LevelHeightAccessor level) {
        FloorSrtgContext result = FloorSrtgContext.get(
            SeededRandomState.of(random), floor, level.getMinBuildHeight(), level.getHeight());
        bindContext(result);
        return result;
    }

    private FloorSrtgContext context(RandomState random) {
        FloorSrtgContext result = FloorSrtgContext.get(
            SeededRandomState.of(random), floor, MIN_Y, HEIGHT);
        bindContext(result);
        return result;
    }

    private void bindContext(FloorSrtgContext context) {
        activeContext = context;
        floorBiomeSource.bind(context);
    }

    private FloorSrtgContext activeContext() {
        FloorSrtgContext current = activeContext;
        if (current != null && current.isClosed()) {
            current = FloorSrtgContext.get(
                current.worldSeed(), floor, current.minY(), current.height());
            bindContext(current);
        }
        return current;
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
        // Keep registered vanilla and modded structure sets whose biome requirements
        // overlap this floor's generated biomes (same filtering as ordinary terrain).
        return ChunkGeneratorStructureState.createForNormal(random, seed, biomeSource, sets);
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
        List<int[]> blockEntities = null;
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
                    if (state.getBlock() instanceof EntityBlock) {
                        if (blockEntities == null) {
                            blockEntities = new ArrayList<>();
                        }
                        blockEntities.add(new int[] {
                            x0 + (index & 15), y, z0 + (index >> 4), stateId
                        });
                    }
                }
            }
        } finally {
            for (LevelChunkSection section : sections) {
                section.release();
            }
        }
        if (blockEntities != null) {
            addBlockEntities(world, chunk, blockEntities);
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

    /**
     * Place third-party underground ores using vanilla's per-feature seed order.
     * SRTG already includes its own ores, trees, plants and structures in its
     * native chunk output, so only foreign underground-ore features are run.
     */
    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        BitSet[] features = modFeatures(level);
        boolean placeStructures = structures.shouldGenerateStructures();
        boolean any = false;
        for (BitSet step : features) {
            if (!step.isEmpty()) {
                any = true;
                break;
            }
        }
        if (!any && !placeStructures) {
            return;
        }

        ChunkPos pos = chunk.getPos();
        SectionPos section = SectionPos.of(pos, level.getMinSection());
        BlockPos origin = section.origin();
        Set<Holder<Biome>> biomes = any ? biomesAround(level, section) : Set.of();
        Registry<Structure> structureRegistry =
            level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Map<Integer, List<Structure>> structuresByStep = placeStructures
            ? structureRegistry.stream().collect(java.util.stream.Collectors.groupingBy(
                structure -> structure.step().ordinal()))
            : Map.of();
        WorldgenRandom random = new WorldgenRandom(
            new XoroshiroRandomSource(RandomSupport.generateUniqueSeed()));
        long decorationSeed = random.setDecorationSeed(
            level.getSeed(), origin.getX(), origin.getZ());

        int steps = GenerationStep.Decoration.values().length;
        int featureSteps = features.length;
        var heights = chunk.getHeightAccessorForGeneration();
        BoundingBox box = new BoundingBox(
            pos.getMinBlockX(), heights.getMinBuildHeight() + 1, pos.getMinBlockZ(),
            pos.getMinBlockX() + 15, heights.getMaxBuildHeight() - 1, pos.getMinBlockZ() + 15);
        for (int step = 0; step < steps; step++) {
            int structureIndex = 0;
            for (Structure structure : structuresByStep.getOrDefault(step, List.of())) {
                random.setFeatureSeed(decorationSeed, structureIndex++, step);
                level.setCurrentlyGenerating(() -> structureRegistry.getResourceKey(structure)
                    .map(Object::toString).orElseGet(structure::toString));
                for (StructureStart start : structures.startsForStructure(section, structure)) {
                    start.placeInChunk(level, structures, this, random, box, pos);
                }
            }
            if (step < featureSteps && !features[step].isEmpty()) {
                placeModFeatures(level, step, features[step], biomes, random,
                    decorationSeed, origin);
            }
        }
        level.setCurrentlyGenerating(null);
    }

    private BitSet[] modFeatures(WorldGenLevel level) {
        BitSet[] current = modFeatures;
        if (current == null) {
            synchronized (this) {
                current = modFeatures;
                if (current == null) {
                    current = findModFeatures(level);
                    modFeatures = current;
                }
            }
        }
        return current;
    }

    /** Find registered foreign features in the explicitly supported decoration steps. */
    private BitSet[] findModFeatures(WorldGenLevel level) {
        Registry<PlacedFeature> registry =
            level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        List<FeatureSorter.StepFeatureData> steps =
            ((ChunkGeneratorAccess) this).terraintool$featuresPerStep().get();
        GenerationStep.Decoration[] decorations = GenerationStep.Decoration.values();
        BitSet[] result = new BitSet[Math.min(steps.size(), decorations.length)];
        for (int step = 0; step < result.length; step++) {
            result[step] = new BitSet();
            if (!MOD_FEATURE_STEPS.contains(decorations[step])) {
                continue;
            }
            List<PlacedFeature> ordered = steps.get(step).features();
            for (int index = 0; index < ordered.size(); index++) {
                ResourceLocation id = registry.getKey(ordered.get(index));
                if (id != null && !NON_MOD_FEATURE_NAMESPACES.contains(id.getNamespace())) {
                    result[step].set(index);
                }
            }
        }
        return result;
    }

    private Set<Holder<Biome>> biomesAround(WorldGenLevel level, SectionPos section) {
        Set<Holder<Biome>> found = new HashSet<>();
        ChunkPos.rangeClosed(section.chunk(), 1).forEach(pos -> {
            for (LevelChunkSection chunkSection : level.getChunk(pos.x, pos.z).getSections()) {
                chunkSection.getBiomes().getAll(found::add);
            }
        });
        found.retainAll(biomeSource.possibleBiomes());
        return found;
    }

    private void placeModFeatures(WorldGenLevel level, int step, BitSet candidates,
            Set<Holder<Biome>> biomes, WorldgenRandom random, long decorationSeed,
            BlockPos origin) {
        FeatureSorter.StepFeatureData data =
            ((ChunkGeneratorAccess) this).terraintool$featuresPerStep().get().get(step);
        BitSet applicable = new BitSet();
        for (Holder<Biome> biome : biomes) {
            List<HolderSet<PlacedFeature>> placed = biome.value().getGenerationSettings().features();
            if (step < placed.size()) {
                for (Holder<PlacedFeature> holder : placed.get(step)) {
                    int index = data.indexMapping().applyAsInt(holder.value());
                    if (index >= 0 && candidates.get(index)) {
                        applicable.set(index);
                    }
                }
            }
        }

        Registry<PlacedFeature> registry =
            level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        for (int index = applicable.nextSetBit(0); index >= 0;
                index = applicable.nextSetBit(index + 1)) {
            PlacedFeature feature = data.features().get(index);
            if (failedModFeatures.contains(feature)) {
                continue;
            }
            random.setFeatureSeed(decorationSeed, index, step);
            level.setCurrentlyGenerating(() -> registry.getResourceKey(feature)
                .map(Object::toString).orElseGet(feature::toString));
            try {
                feature.placeWithBiomeCheck(level, this, random, origin);
            } catch (RuntimeException e) {
                if (failedModFeatures.add(feature)) {
                    LOGGER.warn("Third-party underground feature {} failed on floor {} and will be skipped",
                        registry.getKey(feature), floor, e);
                }
            }
        }
    }

    @Override
    public void createStructures(RegistryAccess access, ChunkGeneratorStructureState state,
            StructureManager structures, ChunkAccess chunk, StructureTemplateManager templates) {
        super.createStructures(access, state, structures, chunk, templates);
    }

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structures, ChunkAccess chunk) {
        super.createReferences(level, structures, chunk);
    }

    @Override
    public Pair<BlockPos, Holder<Structure>> findNearestMapStructure(ServerLevel level,
            HolderSet<Structure> structures, BlockPos pos, int radius, boolean skipKnown) {
        return null;
    }

    @Override
    public WeightedRandomList<MobSpawnSettings.SpawnerData> getMobsAt(
            Holder<Biome> biome, StructureManager structures, MobCategory category, BlockPos pos) {
        FloorSrtgContext world = activeContext();
        return world == null ? super.getMobsAt(biome, structures, category, pos)
            : world.fauna().at(category, pos).orElseGet(
                () -> super.getMobsAt(biome, structures, category, pos));
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        ChunkPos pos = region.getCenter();
        FloorSrtgContext world = FloorSrtgContext.get(
            region.getSeed(), floor, region.getMinBuildHeight(), region.getHeight());
        bindContext(world);
        spawnStructureEntities(region, world, pos);

        BlockPos at = pos.getWorldPosition().atY(region.getMaxBuildHeight() - 1);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(RandomSupport.generateUniqueSeed()));
        random.setDecorationSeed(region.getSeed(), pos.getMinBlockX(), pos.getMinBlockZ());
        Optional<WeightedRandomList<MobSpawnSettings.SpawnerData>> fauna =
            world.fauna().at(MobCategory.CREATURE, at);
        if (fauna.isEmpty()) {
            NaturalSpawner.spawnMobsForChunkGeneration(region, region.getBiome(at), pos, random);
        } else if (!fauna.get().isEmpty()) {
            spawnCreatures(region, fauna.get(), at, pos, random, world.fauna());
        }
    }

    /** Vanilla's chunk-generation animal pass, supplied with the continent's own spawn list. */
    private static void spawnCreatures(ServerLevelAccessor level,
            WeightedRandomList<MobSpawnSettings.SpawnerData> list, BlockPos at, ChunkPos chunk,
            RandomSource random, FloorSrtgFauna fauna) {
        if (!level.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        float chance = level.getBiome(at).value().getMobSettings().getCreatureProbability();
        int x0 = chunk.getMinBlockX();
        int z0 = chunk.getMinBlockZ();
        while (random.nextFloat() < chance) {
            Optional<MobSpawnSettings.SpawnerData> picked = list.getRandom(random);
            if (picked.isEmpty()) {
                continue;
            }
            MobSpawnSettings.SpawnerData data = picked.get();
            EntityType<?> type = data.type;
            int count = data.minCount + random.nextInt(1 + data.maxCount - data.minCount);
            SpawnGroupData group = null;
            int x = x0 + random.nextInt(16);
            int z = z0 + random.nextInt(16);
            int originX = x;
            int originZ = z;
            for (int i = 0; i < count; i++) {
                boolean placed = false;
                for (int tries = 0; !placed && tries < 4; tries++) {
                    BlockPos position = topFreePos(level, type, x, z);
                    boolean anywhere = fauna.anywhere(type, position);
                    if (type.canSummon() && (anywhere
                            ? firm(level, position)
                            : NaturalSpawner.isSpawnPositionOk(
                                SpawnPlacements.getPlacementType(type), level, position, type))) {
                        float width = type.getWidth();
                        double dx = Mth.clamp(x, x0 + width, x0 + 16.0 - width);
                        double dz = Mth.clamp(z, z0 + width, z0 + 16.0 - width);
                        BlockPos spawnPos = BlockPos.containing(dx, position.getY(), dz);
                        if (level.noCollision(type.getAABB(dx, position.getY(), dz))
                                && (anywhere || SpawnPlacements.checkSpawnRules(
                                    type, level, MobSpawnType.CHUNK_GENERATION, spawnPos, level.getRandom()))) {
                            Entity entity;
                            try {
                                entity = type.create(level.getLevel());
                            } catch (Exception e) {
                                LOGGER.warn("Could not create SRTG fauna entity {}", type, e);
                                continue;
                            }
                            if (entity == null) {
                                continue;
                            }
                            entity.moveTo(dx, position.getY(), dz, random.nextFloat() * 360.0F, 0.0F);
                            if (entity instanceof Mob mob
                                    && (anywhere || mob.checkSpawnRules(level, MobSpawnType.CHUNK_GENERATION))
                                    && mob.checkSpawnObstruction(level)) {
                                group = mob.finalizeSpawn(level,
                                    level.getCurrentDifficultyAt(mob.blockPosition()),
                                    MobSpawnType.CHUNK_GENERATION, group, null);
                                level.addFreshEntityWithPassengers(mob);
                                placed = true;
                            }
                        }
                    }
                    x += random.nextInt(5) - random.nextInt(5);
                    z += random.nextInt(5) - random.nextInt(5);
                    while (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16) {
                        x = originX + random.nextInt(5) - random.nextInt(5);
                        z = originZ + random.nextInt(5) - random.nextInt(5);
                    }
                }
            }
        }
    }

    private static boolean firm(LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return !below.isAir() && below.getFluidState().isEmpty()
            && !below.is(net.minecraft.tags.BlockTags.LEAVES)
            && level.getBlockState(pos).getFluidState().isEmpty()
            && level.getRawBrightness(pos, 0) > 8;
    }

    private static BlockPos topFreePos(LevelReader level, EntityType<?> type, int x, int z) {
        int y = level.getHeight(SpawnPlacements.getHeightmapType(type), x, z);
        BlockPos pos = new BlockPos(x, y, z);
        if (SpawnPlacements.getPlacementType(type) == SpawnPlacements.Type.ON_GROUND
                && level.getBlockState(pos.below()).isPathfindable(
                    level, pos.below(), net.minecraft.world.level.pathfinder.PathComputationType.LAND)) {
            return pos.below();
        }
        return pos;
    }

    /** Restore structure containers, signs and other block entities from SRTG's structure marks. */
    private static void addBlockEntities(FloorSrtgContext world, ChunkAccess chunk, List<int[]> at) {
        ChunkPos pos = chunk.getPos();
        Map<Long, String> data = new HashMap<>();
        try {
            JsonObject marks = JsonParser.parseString(world.marks(pos.x, pos.z)).getAsJsonObject();
            JsonArray blockEntities = marks.getAsJsonArray("be");
            if (blockEntities != null) {
                for (JsonElement element : blockEntities) {
                    JsonArray entry = element.getAsJsonArray();
                    data.put(BlockPos.asLong(
                        entry.get(0).getAsInt(), entry.get(1).getAsInt(), entry.get(2).getAsInt()),
                        entry.get(3).getAsString());
                }
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Couldn't read SRTG block-entity marks for floor {} chunk {}", world.floor(), pos, e);
        }

        for (int[] block : at) {
            BlockPos position = new BlockPos(block[0], block[1], block[2]);
            BlockState state = world.state(block[3]);
            String snbt = data.get(position.asLong());
            CompoundTag tag = null;
            if (snbt != null) {
                String id = BLOCK_ENTITY_IDS.computeIfAbsent(
                    state.getBlock(), ignored -> blockEntityId(state, position));
                if (!id.isEmpty() && !REFUSED_BLOCK_ENTITIES.contains(id)) {
                    try {
                        tag = TagParser.parseTag(snbt);
                        tag.putString("id", id);
                    } catch (CommandSyntaxException e) {
                        LOGGER.warn("SRTG block-entity data was invalid on floor {}: {}", world.floor(), e.getMessage());
                    }
                }
            }
            if (tag == null) {
                tag = new CompoundTag();
                tag.putString("id", "DUMMY");
            }
            tag.putInt("x", block[0]);
            tag.putInt("y", block[1]);
            tag.putInt("z", block[2]);
            chunk.setBlockEntityNbt(tag);
        }
    }

    private static String blockEntityId(BlockState state, BlockPos position) {
        if (state.getBlock() instanceof EntityBlock entityBlock) {
            BlockEntity blockEntity = entityBlock.newBlockEntity(position, state);
            if (blockEntity != null) {
                ResourceLocation id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
                if (id != null) {
                    return id.toString();
                }
            }
        }
        return "";
    }

    /** Restore safe non-hostile entities explicitly placed in SRTG structures. */
    private static void spawnStructureEntities(WorldGenRegion region, FloorSrtgContext world, ChunkPos pos) {
        JsonArray entities;
        try {
            JsonObject marks = JsonParser.parseString(world.marks(pos.x, pos.z)).getAsJsonObject();
            entities = marks.getAsJsonArray("entities");
            if (entities == null) {
                return;
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Couldn't read SRTG entity marks for floor {} chunk {}", world.floor(), pos, e);
            return;
        }

        RandomSource random = RandomSource.create(((long) pos.x << 32) ^ (pos.z & 0xFFFFFFFFL));
        for (JsonElement element : entities) {
            JsonArray entry = element.getAsJsonArray();
            double x = entry.get(0).getAsDouble();
            double y = entry.get(1).getAsDouble();
            double z = entry.get(2).getAsDouble();
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(entry.get(3).getAsString()));
            if (type.isEmpty() || type.get().getCategory() == MobCategory.MONSTER
                    || REFUSED_ENTITIES.contains(String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type.get())))) {
                continue;
            }

            CompoundTag tag;
            try {
                String snbt = entry.size() > 4 ? entry.get(4).getAsString() : "";
                tag = snbt.isEmpty() ? new CompoundTag() : TagParser.parseTag(snbt);
            } catch (CommandSyntaxException e) {
                tag = new CompoundTag();
            }
            tag.remove("Passengers");
            tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type.get()).toString());
            float yaw = random.nextFloat() * 360.0F;
            Entity entity = EntityType.loadEntityRecursive(tag, region.getLevel(), loaded -> {
                loaded.moveTo(x, y, z, yaw, 0.0F);
                return loaded;
            });
            if (entity != null) {
                if (entity instanceof Mob mob) {
                    mob.setPersistenceRequired();
                }
                region.addFreshEntityWithPassengers(entity);
            }
        }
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
