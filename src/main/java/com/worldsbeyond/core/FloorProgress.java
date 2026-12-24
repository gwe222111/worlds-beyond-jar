package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;

public final class FloorProgress {
    private static final String DATA_KEY = "WorldsBeyondFloor";
    private static final int MIN_FLOOR = 1;
    private static final int MAX_FLOOR = 100;

    private FloorProgress() {}

    public static int get(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(DATA_KEY)) {
            data.putInt(DATA_KEY, MIN_FLOOR);
        }
        return clamp(data.getInt(DATA_KEY));
    }

    public static void set(ServerPlayer player, int floor) {
        player.getPersistentData().putInt(DATA_KEY, clamp(floor));
    }

    private static int clamp(int floor) {
        return Math.max(MIN_FLOOR, Math.min(MAX_FLOOR, floor));
    }
}
