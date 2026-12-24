package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;

/** Per-player floor progress and permanent record of floors unlocked in the Atlas. */
public final class FloorProgress {
    private static final String DATA_KEY = "WorldsBeyondFloor";
    private static final String HIGHEST_KEY = "WorldsBeyondHighestFloor";
    private static final int MIN_FLOOR = 1;
    private static final int MAX_FLOOR = 100;

    private FloorProgress() {}

    public static int get(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(DATA_KEY)) {
            data.putInt(DATA_KEY, MIN_FLOOR);
        }
        int current = clamp(data.getInt(DATA_KEY));
        unlockThrough(player, current);
        return current;
    }

    /** Highest floor reached by this player; used to keep later Atlas pages hidden until unlocked. */
    public static int getHighestUnlocked(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        int current = data.contains(DATA_KEY) ? clamp(data.getInt(DATA_KEY)) : MIN_FLOOR;
        int highest = data.contains(HIGHEST_KEY) ? clamp(data.getInt(HIGHEST_KEY)) : MIN_FLOOR;
        return Math.max(current, highest);
    }

    public static void set(ServerPlayer player, int floor) {
        int safeFloor = clamp(floor);
        player.getPersistentData().putInt(DATA_KEY, safeFloor);
        unlockThrough(player, safeFloor);
    }

    public static void unlockThrough(ServerPlayer player, int floor) {
        CompoundTag data = player.getPersistentData();
        int unlocked = Math.max(getHighestUnlocked(player), clamp(floor));
        data.putInt(HIGHEST_KEY, unlocked);
    }

    private static int clamp(int floor) {
        return Math.max(MIN_FLOOR, Math.min(MAX_FLOOR, floor));
    }
}
