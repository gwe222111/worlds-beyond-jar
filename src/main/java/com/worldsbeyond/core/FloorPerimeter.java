package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Builds a themed brick perimeter around each 128x128-chunk floor.
 * Optional blocks from supported content mods are resolved by registry ID,
 * so those mods remain optional dependencies.
 */
public final class FloorPerimeter {
    // 35 blocks total: relative Y runs from 0 through 34.
    private static final int WALL_HEIGHT = 34;
    private static final int MIN = FloorBounds.MIN_OFFSET;
    private static final int MAX = FloorBounds.MAX_OFFSET;
    private static final Set<String> MOD_NAMESPACES = Set.of(
        "mowziesmobs", "eternaltales", "alexscaves", "eeeabsmobs",
        "block_factory_bosses", "blockfactorybosses", "cataclysm",
        "iceandfire", "dungeons_and_combat", "dungeonsandcombat"
    );

    private record Palette(Block main, Block accent, Block cap, Block pillar) {}
    private static final Map<Integer, Palette> PALETTE_CACHE = new HashMap<>();

    private FloorPerimeter() {}

    public static void ensure(ServerLevel level) {
        BlockPos center = level.getSharedSpawnPos();
        Palette palette = palette(floorNumber(level));
        // The wall spans 8,192 edge blocks and 35 vertical blocks. A saved cap at
        // the first corner proves the perimeter was generated in this dimension;
        // avoid rewriting hundreds of thousands of blocks on every re-entry.
        if (isAlreadyBuilt(level, center, palette)) return;
        for (int offset = MIN; offset <= MAX; offset++) {
            buildSegment(level, center, center.getX() + offset, center.getZ() + MIN, palette);
            buildSegment(level, center, center.getX() + offset, center.getZ() + MAX, palette);
            if (offset > MIN && offset < MAX) {
                buildSegment(level, center, center.getX() + MIN, center.getZ() + offset, palette);
                buildSegment(level, center, center.getX() + MAX, center.getZ() + offset, palette);
            }
        }
    }

    private static void buildSegment(ServerLevel level, BlockPos center, int x, int z, Palette p) {
        int ground = level.getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int baseY = Math.max(level.getMinBuildHeight() + 1, ground - 2);
        int dx = x - center.getX();
        int dz = z - center.getZ();
        boolean edgeX = dx == MIN || dx == MAX;
        boolean edgeZ = dz == MIN || dz == MAX;
        boolean corner = edgeX && edgeZ;
        boolean tower = corner || Math.floorMod(x + z, 8) == 0 && (edgeX || edgeZ);

        for (int y = baseY; y <= baseY + WALL_HEIGHT; y++) {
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

    private static boolean isAlreadyBuilt(ServerLevel level, BlockPos center, Palette palette) {
        int x = center.getX() + MIN;
        int z = center.getZ() + MIN;
        int ground = level.getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int baseY = Math.max(level.getMinBuildHeight() + 1, ground - 2);
        int topY = baseY + WALL_HEIGHT;
        return level.getBlockState(new BlockPos(x, topY, z)).is(palette.cap())
            && level.getBlockState(new BlockPos(x, topY - 1, z)).is(palette.cap());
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
        int boundedFloor = Math.max(1, Math.min(100, floor));
        return PALETTE_CACHE.computeIfAbsent(boundedFloor, FloorPerimeter::createPalette);
    }

    private static Palette createPalette(int floor) {
        Palette vanilla;
        if (floor <= 10) vanilla = new Palette(Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS,
            Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.CHISELED_STONE_BRICKS);
        else if (floor <= 20) vanilla = new Palette(Blocks.CUT_SANDSTONE, Blocks.CHISELED_SANDSTONE,
            Blocks.SANDSTONE_SLAB, Blocks.SMOOTH_SANDSTONE);
        else if (floor <= 30) vanilla = new Palette(Blocks.PACKED_ICE, Blocks.BLUE_ICE,
            Blocks.PACKED_ICE, Blocks.BLUE_ICE);
        else if (floor <= 40) vanilla = new Palette(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSS_BLOCK,
            Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.CHISELED_STONE_BRICKS);
        else if (floor <= 50) vanilla = new Palette(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
            Blocks.DEEPSLATE_BRICK_SLAB, Blocks.CHISELED_DEEPSLATE);
        else if (floor <= 60) vanilla = new Palette(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.CHISELED_POLISHED_BLACKSTONE);
        else if (floor <= 70) vanilla = new Palette(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE,
            Blocks.PRISMARINE_BRICK_SLAB, Blocks.PRISMARINE);
        else if (floor <= 80) vanilla = new Palette(Blocks.NETHER_BRICKS, Blocks.RED_NETHER_BRICKS,
            Blocks.NETHER_BRICK_SLAB, Blocks.CHISELED_NETHER_BRICKS);
        else if (floor <= 90) vanilla = new Palette(Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK,
            Blocks.END_STONE_BRICK_SLAB, Blocks.PURPUR_PILLAR);
        else if (floor <= 99) vanilla = new Palette(Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.CRYING_OBSIDIAN);
        else vanilla = new Palette(Blocks.REINFORCED_DEEPSLATE, Blocks.OBSIDIAN,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.REINFORCED_DEEPSLATE);

        Block modMain = findModdedBrick(floor, false);
        if (modMain == null) return vanilla;
        Block modAccent = findModdedBrick(floor, true);
        if (modAccent == null) modAccent = vanilla.accent();
        return new Palette(modMain, modAccent, vanilla.cap(), vanilla.pillar());
    }

    /**
     * Selects actual registered brick blocks from supported mods only.
     * Decorative variants (slabs, stairs, walls, buttons) are excluded from
     * the solid wall body. No compile-time dependency on any content mod.
     */
    private static Block findModdedBrick(int floor, boolean alternate) {
        List<String> preferred = preferredNamespaces(floor);
        return ForgeRegistries.BLOCKS.getEntries().stream()
            .map(java.util.Map.Entry::getValue)
            .filter(block -> {
                ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
                if (id == null || !MOD_NAMESPACES.contains(id.getNamespace())) return false;
                String path = id.getPath().toLowerCase(Locale.ROOT);
                if (!path.contains("brick")) return false;
                return !path.contains("slab") && !path.contains("stairs")
                    && !path.contains("wall") && !path.contains("button")
                    && !path.contains("pressure_plate");
            })
            .sorted(Comparator
                .comparingInt((Block block) -> {
                    int index = preferred.indexOf(ForgeRegistries.BLOCKS.getKey(block).getNamespace());
                    return index < 0 ? 100 : index;
                })
                .thenComparing(block -> ForgeRegistries.BLOCKS.getKey(block).toString()))
            .filter(block -> !alternate || block != Blocks.AIR)
            .skip(alternate ? 1 : 0)
            .findFirst().orElse(null);
    }

    private static List<String> preferredNamespaces(int floor) {
        if (floor <= 10) return List.of("mowziesmobs", "eternaltales", "alexscaves", "eeeabsmobs");
        if (floor <= 20) return List.of("eternaltales", "dungeons_and_combat", "dungeonsandcombat");
        if (floor <= 30) return List.of("alexscaves", "eternaltales");
        if (floor <= 40) return List.of("iceandfire", "alexscaves", "mowziesmobs");
        if (floor <= 50) return List.of("dungeons_and_combat", "dungeonsandcombat", "eeeabsmobs");
        if (floor <= 60) return List.of("cataclysm", "eternaltales");
        if (floor <= 70) return List.of("eternaltales", "iceandfire");
        if (floor <= 80) return List.of("cataclysm", "eeeabsmobs");
        if (floor <= 90) return List.of("cataclysm", "eternaltales", "alexscaves");
        return List.of("cataclysm", "eternaltales", "mowziesmobs");
    }
}
