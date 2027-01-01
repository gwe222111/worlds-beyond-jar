package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Randomly places the main-story shrine in the ordinary infinite world. */
public final class MainStorySite {
    private MainStorySite() {}

    public static void ensure(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        String markerId = "main_story_" + level.dimension().location();
        boolean known = AtlasDiscovery.discovered(player).stream().anyMatch(marker -> marker.id().equals(markerId));
        if (known) return;

        for (int attempt = 0; attempt < 64; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            int distance = 24 + level.random.nextInt(48);
            int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
            if (!level.getChunkSource().hasChunk(x >> 4, z >> 4)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos origin = new BlockPos(x, y, z);
            if (!level.getBlockState(origin.below()).isFaceSturdy(level, origin.below(), Direction.UP)) continue;

            boolean clear = true;
            for (int dx = -5; dx <= 5 && clear; dx++) {
                for (int dz = -5; dz <= 5 && clear; dz++) {
                    for (int dy = 0; dy <= 5; dy++) {
                        if (!level.getBlockState(origin.offset(dx, dy, dz)).isAir()) {
                            clear = false;
                            break;
                        }
                    }
                }
            }
            if (!clear) continue;

            Palette palette = palette(level.random.nextInt(3));
            build(level, origin, palette);
            AtlasDiscovery.Marker marker = new AtlasDiscovery.Marker(markerId,
                "Начало основной истории", level.dimension().location().toString(),
                x, y, z, "MAIN_STORY");
            AtlasDiscovery.discover(player, marker);
            AntiqueAtlasBridge.addDiscovered(player, marker);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Атлас обнаружил место начала основной истории. Святилище создано в случайной точке: "
                    + x + ", " + y + ", " + z));
            return;
        }
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "Атлас пока не смог найти место для сюжетного святилища. Открой его позже на открытой местности."));
    }

    private static void build(ServerLevel level, BlockPos origin, Palette palette) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                level.setBlock(origin.offset(dx, 0, dz), edge ? palette.trim : palette.floor, 3);
            }
        }
        for (int dx : new int[]{-3, 3}) {
            for (int dz : new int[]{-3, 3}) {
                for (int dy = 1; dy <= 3; dy++) level.setBlock(origin.offset(dx, dy, dz), palette.pillar, 3);
                level.setBlock(origin.offset(dx, 4, dz), palette.trim, 3);
                level.setBlock(origin.offset(dx, 5, dz), palette.light, 3);
            }
        }
        for (int dx : new int[]{-1, 1}) {
            for (int dy = 1; dy <= 3; dy++) level.setBlock(origin.offset(dx, dy, -4), palette.pillar, 3);
        }
        level.setBlock(origin.offset(0, 3, -4), palette.trim, 3);
        level.setBlock(origin.offset(0, 1, -3), palette.trim, 3);
        level.setBlock(origin, palette.seal, 3);
        level.setBlock(origin.above(), Blocks.LECTERN.defaultBlockState(), 3);
        level.setBlock(origin.offset(0, 1, 2), palette.light, 3);
        level.setBlock(origin.offset(-2, 1, 0), palette.trim, 3);
        level.setBlock(origin.offset(2, 1, 0), palette.trim, 3);
    }

    private static Palette palette(int variant) {
        return switch (variant) {
            case 1 -> new Palette(Blocks.CUT_SANDSTONE.defaultBlockState(),
                Blocks.CHISELED_SANDSTONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(),
                Blocks.LANTERN.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState());
            case 2 -> new Palette(Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
                Blocks.SOUL_LANTERN.defaultBlockState(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            default -> new Palette(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
                Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.SPRUCE_LOG.defaultBlockState(),
                Blocks.LANTERN.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        };
    }

    private record Palette(BlockState floor, BlockState trim, BlockState pillar,
                           BlockState light, BlockState seal) {}
}
