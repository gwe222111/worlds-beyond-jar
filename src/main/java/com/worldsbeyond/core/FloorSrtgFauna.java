package com.worldsbeyond.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-floor continent fauna. Each continent's own lists replace vanilla's
 * animal lists while hostile monsters and open-sea spawns remain vanilla.
 */
public final class FloorSrtgFauna {
    private static final Logger LOGGER = LoggerFactory.getLogger("worldsbeyond");
    private static final Set<MobCategory> MANAGED_CATEGORIES = Set.of(
        MobCategory.CREATURE,
        MobCategory.WATER_CREATURE,
        MobCategory.WATER_AMBIENT,
        MobCategory.AXOLOTLS
    );
    private static final Set<String> UNKNOWN = ConcurrentHashMap.newKeySet();

    private final FloorSrtgContext world;
    private final Map<Long, Long> chunkKeys = new ConcurrentHashMap<>();
    private final Map<Long, Map<MobCategory, WeightedRandomList<MobSpawnSettings.SpawnerData>>> lists
        = new ConcurrentHashMap<>();
    private final Map<Long, Set<EntityType<?>>> anywhere = new ConcurrentHashMap<>();

    FloorSrtgFauna(FloorSrtgContext world) {
        this.world = world;
    }

    /** True when a fauna entry explicitly allows this creature to spawn on any firm ground. */
    public boolean anywhere(EntityType<?> type, BlockPos pos) {
        long key = key(pos);
        Set<EntityType<?>> entities = key < 0 ? null : anywhere.get(key);
        return entities != null && entities.contains(type);
    }

    /** A continent's custom spawn list, or empty when vanilla should decide. */
    public Optional<WeightedRandomList<MobSpawnSettings.SpawnerData>> at(
            MobCategory category, BlockPos pos) {
        if (!MANAGED_CATEGORIES.contains(category)) {
            return Optional.empty();
        }
        long key = key(pos);
        if (key < 0) {
            return Optional.empty();
        }
        Map<MobCategory, WeightedRandomList<MobSpawnSettings.SpawnerData>> byCategory = lists.get(key);
        return Optional.of(byCategory == null
            ? MobSpawnSettings.EMPTY_MOB_LIST
            : byCategory.getOrDefault(category, MobSpawnSettings.EMPTY_MOB_LIST));
    }

    private long key(BlockPos pos) {
        long chunk = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        Long result = chunkKeys.get(chunk);
        if (result == null) {
            result = load(pos.getX(), pos.getZ());
            if (chunkKeys.size() > 1 << 16) {
                chunkKeys.clear();
            }
            Long previous = chunkKeys.putIfAbsent(chunk, result);
            if (previous != null) {
                result = previous;
            }
        }
        return result;
    }

    private long load(int x, int z) {
        JsonObject root;
        try {
            root = JsonParser.parseString(world.fauna(x, z)).getAsJsonObject();
        } catch (RuntimeException e) {
            LOGGER.warn("SRTG fauna data could not be read for floor {} at {}, {}", world.floor(), x, z, e);
            return -1L;
        }

        long key = root.has("key") ? root.get("key").getAsLong() : -1L;
        if (key < 0 || lists.containsKey(key)) {
            return key;
        }

        Map<MobCategory, List<MobSpawnSettings.SpawnerData>> builders =
            new EnumMap<>(MobCategory.class);
        Set<EntityType<?>> addedAnywhere = ConcurrentHashMap.newKeySet();
        if (root.has("spawns") && root.get("spawns").isJsonArray()) {
            for (JsonElement element : root.getAsJsonArray("spawns")) {
                JsonObject spawn = element.getAsJsonObject();
                String id = spawn.get("entity").getAsString();
                Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(
                    new ResourceLocation(id));
                MobCategory category = category(spawn.get("category").getAsString());
                if (type.isEmpty() || category == null) {
                    if (UNKNOWN.add(id)) {
                        LOGGER.warn("SRTG fauna names an entity unavailable in this modpack: {} ({})",
                            id, spawn.get("category").getAsString());
                    }
                    continue;
                }

                int minimum = spawn.get("min").getAsInt();
                int maximum = Math.max(minimum, spawn.get("max").getAsInt());
                int weight = Math.max(1, spawn.get("weight").getAsInt());
                builders.computeIfAbsent(category, ignored -> new ArrayList<>())
                    .add(new MobSpawnSettings.SpawnerData(
                        type.get(), weight, minimum, maximum));

                if (spawn.has("anywhere") && spawn.get("anywhere").getAsBoolean()) {
                    addedAnywhere.add(type.get());
                }
            }
        }

        Map<MobCategory, WeightedRandomList<MobSpawnSettings.SpawnerData>> built =
            new EnumMap<>(MobCategory.class);
        builders.forEach((category, spawns) ->
            built.put(category, WeightedRandomList.create(spawns)));
        lists.putIfAbsent(key, Map.copyOf(built));
        anywhere.putIfAbsent(key, Set.copyOf(addedAnywhere));
        return key;
    }

    private static MobCategory category(String id) {
        for (MobCategory category : MobCategory.values()) {
            if (category.getSerializedName().equals(id)) {
                return category;
            }
        }
        return null;
    }
}
