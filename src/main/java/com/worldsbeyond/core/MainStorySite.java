package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/** Randomly places a themed main-story shrine on the current floor and records it in the player's atlas. */
public final class MainStorySite {
    private MainStorySite() {}

    public static void ensure(ServerPlayer player, int floor) {
        ServerLevel level = player.serverLevel();
        String markerId = "main_story_floor_" + floor + "_" + level.dimension().location();
        boolean known = AtlasDiscovery.discovered(player).stream().anyMatch(m -> m.id().equals(markerId));
        if (known) return;

        for (int attempt = 0; attempt < 64; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            int distance = 12 + level.random.nextInt(24);
            int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos origin = new BlockPos(x, y, z);
            if (!FloorBounds.contains(level, origin, 6) || !level.getChunkSource().hasChunk(origin.getX() >> 4, origin.getZ() >> 4)) continue;
            if (!level.getBlockState(origin.below()).isFaceSturdy(level, origin.below(), net.minecraft.core.Direction.UP)) continue;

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

            Palette palette = palette(floor, level.random.nextInt(3));
            build(level, origin, palette);
            AtlasDiscovery.discover(player, new AtlasDiscovery.Marker(markerId,
                "Начало основной истории — " + FloorCatalog.getZone(floor).title(), floor,
                level.dimension().location().toString(), x, y, z, "MAIN_STORY"));
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Атлас обнаружил место начала основной истории. Сюжетное святилище создано в случайной точке: "
                    + x + ", " + y + ", " + z));
            return;
        }
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "Атлас пока не смог найти место для сюжетного святилища. Открой его позже на открытой местности."));
    }

    private static void build(ServerLevel level, BlockPos o, Palette p) {
        // Raised 9x9 platform with a broken-looking outer rim.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                level.setBlock(o.offset(dx, 0, dz), edge ? p.trim : p.floor, 3);
            }
        }
        // Four corner pillars, each with a cap and a warm/cold beacon block.
        for (int dx : new int[]{-3, 3}) {
            for (int dz : new int[]{-3, 3}) {
                for (int dy = 1; dy <= 3; dy++) level.setBlock(o.offset(dx, dy, dz), p.pillar, 3);
                level.setBlock(o.offset(dx, 4, dz), p.trim, 3);
                level.setBlock(o.offset(dx, 5, dz), p.light, 3);
            }
        }
        // Entrance arch on the north side.
        for (int dx : new int[]{-1, 1}) {
            for (int dy = 1; dy <= 3; dy++) level.setBlock(o.offset(dx, dy, -4), p.pillar, 3);
        }
        level.setBlock(o.offset(0, 3, -4), p.trim, 3);
        level.setBlock(o.offset(0, 1, -3), p.trim, 3);
        // Central story lectern and decorative seal.
        level.setBlock(o, p.seal, 3);
        level.setBlock(o.above(), Blocks.LECTERN.defaultBlockState(), 3);
        level.setBlock(o.offset(0, 1, 2), p.light, 3);
        level.setBlock(o.offset(-2, 1, 0), p.trim, 3);
        level.setBlock(o.offset(2, 1, 0), p.trim, 3);
    }

    private static Palette palette(int floor, int variant) {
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

    private record Palette(BlockState floor, BlockState trim, BlockState pillar,
                           BlockState light, BlockState seal) {}
}
