package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds a themed brick perimeter around each 128x128 floor.
 * The natural terrain inside the perimeter is left untouched.
 */
public final class FloorPerimeter {
    private static final int WALL_HEIGHT = 16;
    private static final int HALF = FloorBounds.HALF_SIZE;

    private record Palette(Block main, Block accent, Block cap, Block pillar) {}

    private FloorPerimeter() {}

    public static void ensure(ServerLevel level) {
        BlockPos center = level.getSharedSpawnPos();
        Palette palette = palette(floorNumber(level));
        int min = -HALF;
        int max = HALF;

        for (int offset = min; offset <= max; offset++) {
            buildSegment(level, center, center.getX() + offset, center.getZ() + min, palette);
            buildSegment(level, center, center.getX() + offset, center.getZ() + max, palette);
            if (offset > min && offset < max) {
                buildSegment(level, center, center.getX() + min, center.getZ() + offset, palette);
                buildSegment(level, center, center.getX() + max, center.getZ() + offset, palette);
            }
        }
    }

    private static void buildSegment(ServerLevel level, BlockPos center, int x, int z, Palette p) {
        int ground = level.getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int baseY = Math.max(level.getMinBuildHeight() + 1, ground - 2);
        boolean corner = Math.abs(x - center.getX()) == HALF
            && Math.abs(z - center.getZ()) == HALF;
        boolean tower = corner || Math.floorMod(x + z, 16) == 0
            && (Math.abs(x - center.getX()) == HALF || Math.abs(z - center.getZ()) == HALF);

        for (int y = baseY; y <= ground + WALL_HEIGHT; y++) {
            int relative = y - baseY;
            Block block;
            if (relative == WALL_HEIGHT || relative == WALL_HEIGHT - 1) {
                block = p.cap();
            } else if (tower && (relative % 5 == 0 || relative == 0)) {
                block = p.pillar();
            } else if (relative % 7 == 0) {
                block = p.accent();
            } else {
                block = p.main();
            }
            level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 3);
        }
    }

    private static int floorNumber(ServerLevel level) {
        String path = level.dimension().location().getPath();
        if (!path.startsWith("floor_")) return 1;
        try {
            return Math.max(1, Math.min(100, Integer.parseInt(path.substring(6))));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    private static Palette palette(int floor) {
        if (floor <= 10) return new Palette(Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.CHISELED_STONE_BRICKS);
        if (floor <= 20) return new Palette(Blocks.CUT_SANDSTONE, Blocks.CHISELED_SANDSTONE,
            Blocks.SANDSTONE_SLAB, Blocks.SMOOTH_SANDSTONE);
        if (floor <= 30) return new Palette(Blocks.PACKED_ICE, Blocks.BLUE_ICE,
            Blocks.PACKED_ICE, Blocks.BLUE_ICE);
        if (floor <= 40) return new Palette(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSS_BLOCK,
            Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.CHISELED_STONE_BRICKS);
        if (floor <= 50) return new Palette(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
            Blocks.DEEPSLATE_BRICK_SLAB, Blocks.CHISELED_DEEPSLATE);
        if (floor <= 60) return new Palette(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.CHISELED_POLISHED_BLACKSTONE);
        if (floor <= 70) return new Palette(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE,
            Blocks.PRISMARINE_BRICK_SLAB, Blocks.PRISMARINE);
        if (floor <= 80) return new Palette(Blocks.NETHER_BRICKS, Blocks.RED_NETHER_BRICKS,
            Blocks.NETHER_BRICK_SLAB, Blocks.CHISELED_NETHER_BRICKS);
        if (floor <= 90) return new Palette(Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK,
            Blocks.END_STONE_BRICK_SLAB, Blocks.PURPUR_PILLAR);
        if (floor <= 99) return new Palette(Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.CRYING_OBSIDIAN);
        return new Palette(Blocks.REINFORCED_DEEPSLATE, Blocks.OBSIDIAN,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.REINFORCED_DEEPSLATE);
    }
}
