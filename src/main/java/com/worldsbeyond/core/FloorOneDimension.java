package com.worldsbeyond.core;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Helpers for the 100 independently generated floor dimensions. */
public final class FloorOneDimension {
    public static final ResourceKey<Level> FLOOR_ONE = keyForFloor(1);

    private FloorOneDimension() {}

    public static ResourceKey<Level> keyForFloor(int floor) {
        int safeFloor = Math.max(1, Math.min(100, floor));
        return ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID, "floor_" + safeFloor));
    }

}
