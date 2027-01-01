package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.util.RandomSource;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Creates one seed-stable, randomly positioned entry structure for each optional
 * story on a floor. The structures are shared by everyone in the world; each
 * player's progress and Atlas discovery remain individual.
 */
public final class AdditionalStorySite {
    private static final Map<String, Optional<BlockPos>> POSITION_CACHE = new ConcurrentHashMap<>();

    /** Drop world-seed keyed placements when an integrated/dedicated server stops. */
    public static void clearCache() {
        POSITION_CACHE.clear();
    }

    private AdditionalStorySite() {}

    public static void ensureFloor(ServerLevel level, int floor) {
        for (AdditionalStoryCatalog.Story story : AdditionalStoryCatalog.forFloor(floor)) {
            createAtSeededPosition(level, story);
        }
    }

    /** Build a single story site; callers can spread a floor's sites across server ticks. */
    public static void ensureStory(ServerLevel level, AdditionalStoryCatalog.Story story) {
        createAtSeededPosition(level, story);
    }

    /** Compatibility entry point used by the network handler. */
    public static BlockPos create(ServerPlayer player, AdditionalStoryCatalog.Story story) {
        return createAtSeededPosition(player.serverLevel(), story);
    }

    private static BlockPos createAtSeededPosition(ServerLevel level, AdditionalStoryCatalog.Story story) {
        BlockPos existing = findSeededPosition(level, story);
        if (existing == null) return null;
        if (!level.getBlockState(existing.above()).is(Blocks.LECTERN)) {
            build(level, existing, story);
        }
        return existing.above();
    }

    private static BlockPos findSeededPosition(ServerLevel level, AdditionalStoryCatalog.Story story) {
        String key = level.getSeed() + "|" + level.dimension().location() + "|" + story.id();
        return POSITION_CACHE.computeIfAbsent(key,
            ignored -> Optional.ofNullable(searchSeededPosition(level, story))).orElse(null);
    }

    /** Deterministic placement search is performed once per world/story instead of every player tick. */
    private static BlockPos searchSeededPosition(ServerLevel level, AdditionalStoryCatalog.Story story) {
        long seed = level.getSeed() ^ ((long) story.id().hashCode() * 0x9E3779B97F4A7C15L);
        RandomSource random = RandomSource.create(seed);
        BlockPos spawn = level.getSharedSpawnPos();
        for (int attempt = 0; attempt < 48; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            int distance = 18 + random.nextInt(27);
            int x = spawn.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = spawn.getZ() + (int) Math.round(Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos origin = new BlockPos(x, y, z);
            for (int dy = -3; dy <= 3; dy++) {
                BlockPos possibleLectern = origin.offset(0, dy, 0);
                if (level.getBlockState(possibleLectern).is(Blocks.LECTERN)) {
                    return possibleLectern.below();
                }
            }
            if (!FloorBounds.contains(level, origin, 5)) continue;
            if (!level.getBlockState(origin).isAir()
                || !level.getBlockState(origin.below()).isFaceSturdy(level, origin.below(), Direction.UP)) continue;

            boolean clear = true;
            for (int dx = -4; dx <= 4 && clear; dx++) {
                for (int dz = -4; dz <= 4 && clear; dz++) {
                    for (int dy = 1; dy <= 6; dy++) {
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

    private static void build(ServerLevel level, BlockPos o, AdditionalStoryCatalog.Story story) {
        Palette p = palette(story.floor(), story.type());
        int variant = Math.floorMod(story.id().hashCode(), 5);

        // A distinct footprint and silhouette for each story entry.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                if (variant == 1 && edge && (dx + dz) % 2 == 0) continue;
                if (variant == 2 && Math.abs(dx) + Math.abs(dz) > 6) continue;
                level.setBlock(o.offset(dx, 0, dz), corner ? p.trim : edge ? p.trim : p.floor, 3);
            }
        }

        int[][] pillars = variant == 3
            ? new int[][]{{0,-3},{3,0},{0,3},{-3,0}}
            : new int[][]{{-3,-3},{3,-3},{-3,3},{3,3}};
        for (int[] pillar : pillars) {
            for (int dy = 1; dy <= (variant == 4 ? 4 : 3); dy++) {
                level.setBlock(o.offset(pillar[0], dy, pillar[1]), p.pillar, 3);
            }
            level.setBlock(o.offset(pillar[0], variant == 4 ? 5 : 4, pillar[1]), p.light, 3);
        }

        if (variant == 1) {
            for (int dx : new int[]{-1, 1}) {
                for (int dy = 1; dy <= 3; dy++) level.setBlock(o.offset(dx, dy, -4), p.pillar, 3);
            }
            level.setBlock(o.offset(0, 3, -4), p.trim, 3);
        } else if (variant == 2) {
            for (int dy = 1; dy <= 4; dy++) level.setBlock(o.above(dy), p.pillar, 3);
            level.setBlock(o.above(5), p.light, 3);
        } else if (variant == 4) {
            level.setBlock(o.offset(0, 1, -4), p.trim, 3);
            level.setBlock(o.offset(0, 2, -4), p.trim, 3);
        }

        level.setBlock(o, p.seal, 3);
        level.setBlock(o.above(), Blocks.LECTERN.defaultBlockState(), 3);
    }

    private static Palette palette(int floor, AdditionalStoryCatalog.StoryType type) {
        if (type == AdditionalStoryCatalog.StoryType.DARK_CULT) {
            return new Palette(Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(),
                Blocks.SOUL_LANTERN.defaultBlockState(), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
        }
        if (type == AdditionalStoryCatalog.StoryType.DUNGEON) {
            return new Palette(Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
                Blocks.SOUL_LANTERN.defaultBlockState(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        }
        if (type == AdditionalStoryCatalog.StoryType.CIVILIZATION) {
            return new Palette(Blocks.CUT_SANDSTONE.defaultBlockState(),
                Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(),
                Blocks.LANTERN.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        }
        if (type == AdditionalStoryCatalog.StoryType.DIVINE_TRIAL) {
            return new Palette(Blocks.QUARTZ_BLOCK.defaultBlockState(),
                Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.QUARTZ_PILLAR.defaultBlockState(),
                Blocks.END_ROD.defaultBlockState(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        }
        if (type == AdditionalStoryCatalog.StoryType.MONSTER_HUNT) {
            return new Palette(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
                Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.LANTERN.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        }
        if (floor <= 10) return new Palette(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
            Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.SPRUCE_LOG.defaultBlockState(),
            Blocks.LANTERN.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        if (floor <= 20) return new Palette(Blocks.SANDSTONE.defaultBlockState(),
            Blocks.CUT_SANDSTONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(),
            Blocks.LANTERN.defaultBlockState(), Blocks.CHISELED_SANDSTONE.defaultBlockState());
        if (floor <= 30) return new Palette(Blocks.PACKED_ICE.defaultBlockState(),
            Blocks.BLUE_ICE.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(),
            Blocks.SOUL_LANTERN.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        if (floor <= 40) return new Palette(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
            Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.JUNGLE_LOG.defaultBlockState(),
            Blocks.LANTERN.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        if (floor <= 50) return new Palette(Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
            Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
            Blocks.SOUL_LANTERN.defaultBlockState(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        if (floor <= 60) return new Palette(Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
            Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
            Blocks.SOUL_LANTERN.defaultBlockState(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        if (floor <= 70) return new Palette(Blocks.BLACKSTONE.defaultBlockState(),
            Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.BASALT.defaultBlockState(),
            Blocks.SOUL_LANTERN.defaultBlockState(), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
        if (floor <= 90) return new Palette(Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
            Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
            Blocks.SOUL_LANTERN.defaultBlockState(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        return new Palette(Blocks.QUARTZ_BRICKS.defaultBlockState(),
            Blocks.QUARTZ_BLOCK.defaultBlockState(), Blocks.PURPUR_PILLAR.defaultBlockState(),
            Blocks.END_ROD.defaultBlockState(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
    }

    /** Reveal story entrances on each player's map when they explore nearby. */
    public static void discoverNearby(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int floor = FloorProgress.get(player);
        BlockPos playerPos = player.blockPosition();
        for (AdditionalStoryCatalog.Story story : AdditionalStoryCatalog.forFloor(floor)) {
            BlockPos base = findSeededPosition(level, story);
            if (base == null) continue;
            BlockPos entrance = base.above();
            if (entrance.distSqr(playerPos) > 32.0D * 32.0D) continue;
            boolean added = AtlasDiscovery.discover(player, new AtlasDiscovery.Marker(
                story.id() + "_site", "Начало истории: " + story.title(), story.floor(),
                level.dimension().location().toString(), entrance.getX(), entrance.getY(),
                entrance.getZ(), "STORY_SITE"));
            if (added) {
                AntiqueAtlasBridge.addDiscovered(player, new AtlasDiscovery.Marker(
                    story.id() + "_site", "Начало истории: " + story.title(), story.floor(),
                    level.dimension().location().toString(), entrance.getX(), entrance.getY(),
                    entrance.getZ(), "STORY_SITE"));
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "Атлас обнаружил начало истории «" + story.title() + "». Место отмечено на карте."));
            }
        }
    }

    public static boolean visit(ServerPlayer player, BlockPos clicked) {
        int floor = FloorProgress.get(player);
        ServerLevel level = player.serverLevel();
        for (AdditionalStoryCatalog.Story story : AdditionalStoryCatalog.forFloor(floor)) {
            BlockPos base = findSeededPosition(level, story);
            if (base == null || !base.above().equals(clicked)) continue;

            AdditionalStoryProgress.State state = AdditionalStoryProgress.get(player, story.id());
            if (state == AdditionalStoryProgress.State.COMPLETED) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "Эта история уже завершена: " + story.title()));
                return true;
            }
            if (state == AdditionalStoryProgress.State.NOT_STARTED) {
                AdditionalStoryProgress.start(player, story.id());
            }
            AtlasDiscovery.Marker marker = new AtlasDiscovery.Marker(
                story.id() + "_site", "Начало истории: " + story.title(), story.floor(),
                level.dimension().location().toString(), clicked.getX(), clicked.getY(),
                clicked.getZ(), "STORY_SITE");
            if (AtlasDiscovery.discover(player, marker)) {
                AntiqueAtlasBridge.addDiscovered(player, marker);
            }
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Началась дополнительная история: " + story.title() + ". " + story.objective()));
            return true;
        }
        return false;
    }

    private record Palette(BlockState floor, BlockState trim, BlockState pillar,
                           BlockState light, BlockState seal) {}
}
