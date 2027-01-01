package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.util.RandomSource;

/**
 * Creates a seed-stable, randomly placed arena for the main boss of each floor.
 * The arena is only a location/architecture scaffold: boss entity spawning and
 * encounter logic are handled separately once each entity integration is verified.
 */
public final class BossArenaSite {
    private static final Map<String, Optional<BlockPos>> ARENA_POSITIONS = new ConcurrentHashMap<>();

    /** Drop world-seed keyed arena placements when an integrated/dedicated server stops. */
    public static void clearCache() {
        ARENA_POSITIONS.clear();
    }

    private BossArenaSite() {}

    public static void ensureFloor(ServerLevel level, int floor) {
        BossCatalog.Boss boss = BossCatalog.forFloor(floor).stream().findFirst().orElse(null);
        if (boss == null) return;
        BlockPos origin = locate(level, boss);
        if (origin == null) return;

        // Floor 1 uses Remnantia's own Tidal Ring structure; do not overwrite it
        // with the small placeholder platform used by the other unfinished arenas.
        if (floor != 1 && !level.getBlockState(origin).is(marker(floor).getBlock())
                && !level.getBlockState(origin).is(Blocks.BEACON)) {
            build(level, origin, floor);
        }

        // Optional mod integrations. A beacon records a successful one-time spawn,
        // so defeated bosses are not recreated every time the floor is loaded.
        if ((floor == 1 || floor == 9) && !level.getBlockState(origin).is(Blocks.BEACON)) {
            if (floor == 1) {
                spawnOptionalBoss(level, origin, "blue_skies", "starlit_crusher");
            } else {
                spawnOptionalBoss(level, origin, "mowziesmobs", "ferrous_wroughtnaut");
            }
        }
    }

    private static void spawnOptionalBoss(ServerLevel level, BlockPos arenaFloor,
                                          String namespace, String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, path);
        if (!ForgeRegistries.ENTITY_TYPES.containsKey(id)) return;
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
        Entity boss = type.create(level);
        if (boss == null) return;
        boss.moveTo(arenaFloor.getX() + 0.5D, arenaFloor.getY() + 1.0D,
            arenaFloor.getZ() + 0.5D, 0.0F, 0.0F);
        if (level.addFreshEntity(boss)) {
            level.setBlock(arenaFloor, Blocks.BEACON.defaultBlockState(), 3);
        }
    }

    /** Reveal the boss arena when the player gets close enough to recognize it. */
    public static void discoverNearby(ServerPlayer player) {
        int floor = FloorProgress.get(player);
        BossCatalog.Boss boss = BossCatalog.forFloor(floor).stream().findFirst().orElse(null);
        if (boss == null) return;
        BlockPos origin = locate(player.serverLevel(), boss);
        if (origin == null || origin.distSqr(player.blockPosition()) > 36.0D * 36.0D) return;
        boolean added = AtlasDiscovery.discover(player, new AtlasDiscovery.Marker(
            "boss_arena_" + floor, "Арена: " + boss.name(), floor,
            player.serverLevel().dimension().location().toString(),
            origin.getX(), origin.getY(), origin.getZ(), "BOSS_ARENA"));
        if (added) {
            AntiqueAtlasBridge.addDiscovered(player, new AtlasDiscovery.Marker(
                "boss_arena_" + floor, "Арена: " + boss.name(), floor,
                player.serverLevel().dimension().location().toString(),
                origin.getX(), origin.getY(), origin.getZ(), "BOSS_ARENA"));
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Атлас обнаружил арену босса: " + boss.name() + ". Она отмечена на карте."));
        }
    }

    public static boolean visit(ServerPlayer player, BlockPos clicked) {
        int floor = FloorProgress.get(player);
        BossCatalog.Boss boss = BossCatalog.forFloor(floor).stream().findFirst().orElse(null);
        if (boss == null) return false;
        BlockPos origin = locate(player.serverLevel(), boss);
        if (origin == null || origin.distSqr(clicked) > 100.0D) return false;
        boolean discovered = AtlasDiscovery.discover(player, new AtlasDiscovery.Marker(
            "boss_arena_" + floor, "Арена: " + boss.name(), floor,
            player.serverLevel().dimension().location().toString(),
            origin.getX(), origin.getY(), origin.getZ(), "BOSS_ARENA"));
        if (discovered) {
            AntiqueAtlasBridge.addDiscovered(player, new AtlasDiscovery.Marker(
                "boss_arena_" + floor, "Арена: " + boss.name(), floor,
                player.serverLevel().dimension().location().toString(),
                origin.getX(), origin.getY(), origin.getZ(), "BOSS_ARENA"));
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Атлас обнаружил арену босса этажа " + floor + ": " + boss.name()
                    + ". Арена отмечена на карте."));
        }
        return true;
    }

    private static BlockPos locate(ServerLevel level, BossCatalog.Boss boss) {
        String key = level.getSeed() + "|" + level.dimension().location() + "|" + boss.id();
        return ARENA_POSITIONS.computeIfAbsent(key, ignored -> Optional.ofNullable(
            boss.floor() == 1 ? locateRemnantiaArena(level) : locateProceduralArena(level, boss))).orElse(null);
    }

    /** Expensive heightmap and clearance checks are cached for each world/boss pair. */
    private static BlockPos locateProceduralArena(ServerLevel level, BossCatalog.Boss boss) {
        long seed = level.getSeed() ^ ((long) boss.id().hashCode() * 0xD6E8FEB86659FD93L);
        RandomSource random = RandomSource.create(seed);
        BlockPos spawn = level.getSharedSpawnPos();
        for (int attempt = 0; attempt < 64; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            int distance = 24 + random.nextInt(25);
            int x = spawn.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = spawn.getZ() + (int) Math.round(Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos origin = new BlockPos(x, y, z);
            if (!FloorBounds.contains(level, origin, 7) || !level.getChunkSource().hasChunk(origin.getX() >> 4, origin.getZ() >> 4)) continue;
            if (!level.getBlockState(origin.below()).isFaceSturdy(level, origin.below(), Direction.UP)) continue;
            boolean clear = true;
            for (int dx = -6; dx <= 6 && clear; dx++) {
                for (int dz = -6; dz <= 6 && clear; dz++) {
                    for (int dy = 0; dy <= 9; dy++) {
                        if (!level.getBlockState(origin.offset(dx, dy, dz)).isAir()) {
                            clear = false;
                            break;
                        }
                    }
                }
            }
            if (clear) return origin;
        }
        return null;
    }

    /**
     * Finds the Remnantia Tidal Ring (or, on older Remnantia releases, the
     * nearest registered Remnantia ruin) and chooses a clear, solid spot inside it.
     * The structure itself is generated by Remnantia; Worlds Beyond only adds the boss.
     */
    private static BlockPos locateRemnantiaArena(ServerLevel level) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<Holder<Structure>> remnantia = new ArrayList<>();
        List<Holder<Structure>> tidalRings = new ArrayList<>();

        for (ResourceLocation id : registry.keySet()) {
            if (!"remnantia".equals(id.getNamespace())) continue;
            registry.getHolder(ResourceKey.create(Registries.STRUCTURE, id)).ifPresent(holder -> {
                remnantia.add(holder);
                String path = id.getPath().toLowerCase(Locale.ROOT);
                if (path.contains("tidal") || path.contains("ring")) tidalRings.add(holder);
            });
        }

        List<Holder<Structure>> candidates = tidalRings.isEmpty() ? remnantia : tidalRings;
        if (candidates.isEmpty()) return null;

        BlockPos spawn = level.getSharedSpawnPos();
        Pair<BlockPos, Holder<Structure>> nearest = level.getChunkSource().getGenerator()
            .findNearestMapStructure(level, HolderSet.direct(candidates), spawn, 64, false);
        if (nearest == null || !FloorBounds.contains(level, nearest.getFirst(), 24)) return null;

        BlockPos structurePos = nearest.getFirst();
        level.getChunk(structurePos.getX() >> 4, structurePos.getZ() >> 4);
        StructureStart start = level.structureManager()
            .getStructureAt(structurePos, nearest.getSecond().value());
        if (start == null || !start.isValid()) return null;

        return findSafeBossFloor(level, start.getBoundingBox());
    }

    /** Find a dry, supported spawn point near the centre of the structure bounds. */
    private static BlockPos findSafeBossFloor(ServerLevel level, BoundingBox bounds) {
        int centerX = (bounds.minX() + bounds.maxX()) / 2;
        int centerZ = (bounds.minZ() + bounds.maxZ()) / 2;
        int minY = Math.max(level.getMinBuildHeight() + 1, bounds.minY());
        int maxY = Math.min(level.getMaxBuildHeight() - 7, bounds.maxY());

        for (int radius = 0; radius <= 24; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (radius > 0 && Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int x = centerX + dx;
                    int z = centerZ + dz;
                    if (x < bounds.minX() || x > bounds.maxX()
                            || z < bounds.minZ() || z > bounds.maxZ()) continue;

                    for (int y = minY; y <= maxY; y++) {
                        BlockPos floor = new BlockPos(x, y, z);
                        BlockState support = level.getBlockState(floor);
                        if (!support.isFaceSturdy(level, floor, Direction.UP)) continue;

                        boolean clear = true;
                        for (int dy = 1; dy <= 6; dy++) {
                            BlockPos airPos = floor.above(dy);
                            if (!level.getBlockState(airPos).isAir()
                                    || !level.getFluidState(airPos).isEmpty()) {
                                clear = false;
                                break;
                            }
                        }
                        if (clear) return floor;
                    }
                }
            }
        }
        return null;
    }

    private static void build(ServerLevel level, BlockPos o, int floor) {
        Palette p = palette(floor);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                int radius = Math.max(Math.abs(dx), Math.abs(dz));
                BlockState state = radius == 6 ? p.trim : radius >= 4 ? p.floor : p.inner;
                if (radius == 6 && (dx + dz) % 3 == 0) continue;
                level.setBlock(o.offset(dx, 0, dz), state, 3);
            }
        }
        for (int[] corner : new int[][]{{-5,-5},{5,-5},{-5,5},{5,5}}) {
            for (int dy = 1; dy <= 4; dy++) level.setBlock(o.offset(corner[0], dy, corner[1]), p.pillar, 3);
            level.setBlock(o.offset(corner[0], 5, corner[1]), p.light, 3);
        }
        for (int[] side : new int[][]{{0,-5},{5,0},{0,5},{-5,0}}) {
            level.setBlock(o.offset(side[0], 1, side[1]), p.trim, 3);
            level.setBlock(o.offset(side[0], 2, side[1]), p.light, 3);
        }
        level.setBlock(o, marker(floor), 3);
        level.setBlock(o.above(), Blocks.LODESTONE.defaultBlockState(), 3);
    }

    private static BlockState marker(int floor) {
        return floor % 10 == 0 ? Blocks.RESPAWN_ANCHOR.defaultBlockState()
            : Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
    }

    private static Palette palette(int floor) {
        if (floor <= 10) return new Palette(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
            Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
            Blocks.SPRUCE_LOG.defaultBlockState(), Blocks.LANTERN.defaultBlockState());
        if (floor <= 20) return new Palette(Blocks.SANDSTONE.defaultBlockState(),
            Blocks.CUT_SANDSTONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(),
            Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.LANTERN.defaultBlockState());
        if (floor <= 30) return new Palette(Blocks.PACKED_ICE.defaultBlockState(),
            Blocks.BLUE_ICE.defaultBlockState(), Blocks.ICE.defaultBlockState(),
            Blocks.PACKED_ICE.defaultBlockState(), Blocks.SOUL_LANTERN.defaultBlockState());
        if (floor <= 40) return new Palette(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
            Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.JUNGLE_LOG.defaultBlockState(),
            Blocks.MOSSY_COBBLESTONE.defaultBlockState(), Blocks.LANTERN.defaultBlockState());
        if (floor <= 60) return new Palette(Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
            Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
            Blocks.CHISELED_DEEPSLATE.defaultBlockState(), Blocks.SOUL_LANTERN.defaultBlockState());
        if (floor <= 70) return new Palette(Blocks.BLACKSTONE.defaultBlockState(),
            Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.BASALT.defaultBlockState(),
            Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), Blocks.SOUL_LANTERN.defaultBlockState());
        if (floor <= 90) return new Palette(Blocks.AMETHYST_BLOCK.defaultBlockState(),
            Blocks.POLISHED_BLACKSTONE.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
            Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.SOUL_LANTERN.defaultBlockState());
        return new Palette(Blocks.QUARTZ_BRICKS.defaultBlockState(),
            Blocks.QUARTZ_BLOCK.defaultBlockState(), Blocks.PURPUR_BLOCK.defaultBlockState(),
            Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), Blocks.END_ROD.defaultBlockState());
    }

    private record Palette(BlockState trim, BlockState floor, BlockState inner,
                           BlockState pillar, BlockState light) {}
}
