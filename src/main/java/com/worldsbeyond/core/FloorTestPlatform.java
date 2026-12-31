package com.worldsbeyond.core;

import net.minecraft.server.level.ServerLevel;

/**
 * Retained as a compatibility hook for existing entry points.
 * Floors now use their configured procedural terrain instead of a test platform.
 */
public final class FloorTestPlatform {
    private FloorTestPlatform() {}

    public static void ensure(ServerLevel level) {
        // Intentionally empty: never overwrite the procedural terrain with a stone pad.
    }
}
