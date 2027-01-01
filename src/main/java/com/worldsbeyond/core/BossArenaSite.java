package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Seed-stable world boss landmark discovery for the ordinary infinite world. */
public final class BossArenaSite {
    private static final Map<String, BlockPos> ARENA_POSITIONS = new ConcurrentHashMap<>();

    private BossArenaSite() {}

    public static void clearCache() {
        ARENA_POSITIONS.clear();
    }

    private static BossCatalog.Boss bossFor(ServerLevel level) {
        var bosses = BossCatalog.all();
        if (bosses.isEmpty()) return null;
        int index = (int) Math.floorMod(level.getSeed(), bosses.size());
        return bosses.get(index);
    }

    private static BlockPos locate(ServerLevel level, BossCatalog.Boss boss) {
        String key = level.getSeed() + "|" + level.dimension().location() + "|" + boss.id();
        BlockPos cached = ARENA_POSITIONS.get(key);
        if (cached != null) return cached;

        RandomSource random = RandomSource.create(level.getSeed()
            ^ ((long) boss.id().hashCode() * 0xD6E8FEB86659FD93L));
        BlockPos spawn = level.getSharedSpawnPos();
        double angle = random.nextDouble() * Math.PI * 2.0D;
        int distance = 96 + random.nextInt(160);
        int x = spawn.getX() + (int) Math.round(Math.cos(angle) * distance);
        int z = spawn.getZ() + (int) Math.round(Math.sin(angle) * distance);
        if (!level.getChunkSource().hasChunk(x >> 4, z >> 4)) return null;

        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos origin = new BlockPos(x, y, z);
        if (!level.getBlockState(origin.below()).isFaceSturdy(level, origin.below(), Direction.UP)) return null;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int dy = 0; dy <= 6; dy++) {
                    if (!level.getBlockState(origin.offset(dx, dy, dz)).isAir()) return null;
                }
            }
        }
        ARENA_POSITIONS.put(key, origin);
        return origin;
    }

    /** Reveal the world boss landmark when the player explores its vicinity. */
    public static void discoverNearby(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BossCatalog.Boss boss = bossFor(level);
        if (boss == null) return;
        BlockPos origin = locate(level, boss);
        if (origin == null || origin.distSqr(player.blockPosition()) > 36.0D * 36.0D) return;
        AtlasDiscovery.Marker marker = new AtlasDiscovery.Marker(
            "world_boss_" + boss.id(), "Логово: " + boss.name(),
            level.dimension().location().toString(), origin.getX(), origin.getY(), origin.getZ(), "BOSS_ARENA");
        if (AtlasDiscovery.discover(player, marker)) {
            AntiqueAtlasBridge.addDiscovered(player, marker);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Атлас обнаружил логово босса «" + boss.name() + "». Оно отмечено на карте."));
        }
    }

    public static boolean visit(ServerPlayer player, BlockPos clicked) {
        ServerLevel level = player.serverLevel();
        BossCatalog.Boss boss = bossFor(level);
        if (boss == null) return false;
        BlockPos origin = locate(level, boss);
        if (origin == null || origin.distSqr(clicked) > 100.0D) return false;
        AtlasDiscovery.Marker marker = new AtlasDiscovery.Marker(
            "world_boss_" + boss.id(), "Логово: " + boss.name(),
            level.dimension().location().toString(), origin.getX(), origin.getY(), origin.getZ(), "BOSS_ARENA");
        if (AtlasDiscovery.discover(player, marker)) AntiqueAtlasBridge.addDiscovered(player, marker);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "Ты обнаружил место, связанное с боссом «" + boss.name() + "»."));
        return true;
    }
}
