package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Creates a small story entry point at a randomized, safe surface position in the current generated terrain. */
public final class AdditionalStorySite {
    private static final String ROOT = "WorldsBeyondStorySites";
    private AdditionalStorySite() {}

    public static BlockPos create(ServerPlayer player, AdditionalStoryCatalog.Story story) {
        ServerLevel level = player.serverLevel();
        BlockPos existing = storedPosition(player, story.id());
        if (existing != null && level.dimension().location().toString()
            .equals(data(player).getString(story.id() + "_dimension"))) return existing;

        for (int attempt = 0; attempt < 48; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            int distance = 72 + level.random.nextInt(145);
            int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
            if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, player.blockPosition().getY(), z))) continue;

            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.hasChunkAt(pos) || !level.getBlockState(pos).isAir()
                || !level.getBlockState(pos.above()).isAir()
                || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;

            BlockState site = Blocks.LECTERN.defaultBlockState();
            if (!level.setBlock(pos, site, 3)) continue;
            CompoundTagAccess.save(player, story.id(), pos, level.dimension().location().toString());
            AtlasDiscovery.discover(player, new AtlasDiscovery.Marker(
                story.id() + "_site", "Начало истории: " + story.title(), story.floor(),
                level.dimension().location().toString(), x, y, z, "STORY_SITE"));
            return pos;
        }
        return null;
    }

    public static boolean visit(ServerPlayer player, BlockPos clicked) {
        for (AdditionalStoryCatalog.Story story :
            AdditionalStoryCatalog.forFloor(FloorProgress.get(player))) {
            if (AdditionalStoryProgress.get(player, story.id()) != AdditionalStoryProgress.State.ACTIVE) continue;
            BlockPos site = storedPosition(player, story.id());
            if (site == null || !site.equals(clicked)) continue;
            var tag = data(player);
            String visitedKey = story.id() + "_visited";
            if (tag.getBoolean(visitedKey)) return false;
            tag.putBoolean(visitedKey, true);
            return true;
        }
        return false;
    }

    private static BlockPos storedPosition(ServerPlayer player, String id) {
        var tag = data(player);
        if (!tag.contains(id + "_x")) return null;
        return new BlockPos(tag.getInt(id + "_x"), tag.getInt(id + "_y"), tag.getInt(id + "_z"));
    }

    private static net.minecraft.nbt.CompoundTag data(ServerPlayer player) {
        var root = player.getPersistentData();
        if (!root.contains(ROOT, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            root.put(ROOT, new net.minecraft.nbt.CompoundTag());
        }
        return root.getCompound(ROOT);
    }

    private static final class CompoundTagAccess {
        private static void save(ServerPlayer player, String id, BlockPos pos, String dimension) {
            var tag = data(player);
            tag.putInt(id + "_x", pos.getX());
            tag.putInt(id + "_y", pos.getY());
            tag.putInt(id + "_z", pos.getZ());
            tag.putString(id + "_dimension", dimension);
            tag.putBoolean(id + "_visited", false);
        }
    }
}
