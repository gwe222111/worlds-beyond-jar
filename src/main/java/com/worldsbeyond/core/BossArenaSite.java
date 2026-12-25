package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
    private BossArenaSite() {}

    public static void ensureFloor(ServerLevel level, int floor) {
        BossCatalog.Boss boss = BossCatalog.forFloor(floor).stream().findFirst().orElse(null);
        if (boss == null) return;
        BlockPos origin = locate(level, boss);
        if (origin == null) return;

        if (!level.getBlockState(origin).is(marker(floor).getBlock())
                && !level.getBlockState(origin).is(Blocks.BEACON)) {
            build(level, origin, floor);
        }

        // Floor 9's Ferrous Wroughtnaut is an actual optional integration.
        // A beacon at the arena center records that its one-time spawn was attempted,
        // preventing a defeated boss from respawning on every dimension visit.
        if (floor == 9 && !level.getBlockState(origin).is(Blocks.BEACON)) {
            spawnFerrousWroughtnaut(level, origin);
        }
    }

    private static void spawnFerrousWroughtnaut(ServerLevel level, BlockPos arenaFloor) {
        ResourceLocation id = new ResourceLocation("mowziesmobs", "ferrous_wroughtnaut");
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            level.getServer().getPlayerList().broadcastSystemMessage(
                net.minecraft.network.chat.Component.literal(
                    "Worlds Beyond: для босса 9-го этажа нужен Mowzie's Mobs."),
                false);
            return;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        Entity boss = type.create(level).orElse(null);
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
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Атлас обнаружил арену босса этажа " + floor + ": " + boss.name()
                    + ". Арена отмечена на карте."));
        }
        return true;
    }

    private static BlockPos locate(ServerLevel level, BossCatalog.Boss boss) {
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
            if (!FloorBounds.contains(level, origin, 7) || !level.hasChunkAt(origin)) continue;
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
