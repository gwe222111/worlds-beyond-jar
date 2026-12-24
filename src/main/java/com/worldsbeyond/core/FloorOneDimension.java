package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class FloorOneDimension {
    public static final ResourceKey<Level> FLOOR_ONE = ResourceKey.create(
        Registries.DIMENSION,
        new ResourceLocation(WorldsBeyond.MOD_ID, "floor_1")
    );

    private FloorOneDimension() {}

    public static void prepareSpawn(ServerLevel level) {
        BlockPos center = new BlockPos(0, 100, 0);

        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setBlockAndUpdate(center.offset(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState());
                level.setBlockAndUpdate(center.offset(x, 1, z), Blocks.SNOW_BLOCK.defaultBlockState());
            }
        }

        level.setBlockAndUpdate(center.above(1), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center.above(2), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center.above(3), Blocks.AIR.defaultBlockState());
        level.setWeatherParameters(0, 12000, false, true);
    }

    @SubscribeEvent
    public static void keepWinter(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        if (level.dimension().equals(FLOOR_ONE) && !level.isRaining()) {
            level.setWeatherParameters(0, 12000, false, true);
        }
    }
}
