package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Per-player story state, stored server-side in player persistent data. */
public final class AdditionalStoryProgress {
    public enum State { NOT_STARTED, ACTIVE, COMPLETED }

    private static final String ROOT = "WorldsBeyondAdditionalStories";
    private AdditionalStoryProgress() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, CompoundTag.TAG_COMPOUND)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }

    public static State get(ServerPlayer player, String storyId) {
        String value = data(player).getString(storyId);
        return switch (value) {
            case "active" -> State.ACTIVE;
            case "completed" -> State.COMPLETED;
            default -> State.NOT_STARTED;
        };
    }

    public static boolean start(ServerPlayer player, String storyId) {
        AdditionalStoryCatalog.Story story = AdditionalStoryCatalog.byId(storyId);
        if (story == null || story.floor() != FloorProgress.get(player)) return false;
        if (get(player, storyId) != State.NOT_STARTED) return false;
        data(player).putString(storyId, "active");
        return true;
    }

    /** Called only by trusted server-side objective handlers once all objectives are verified. */
    public static boolean complete(ServerPlayer player, String storyId) {
        if (get(player, storyId) != State.ACTIVE) return false;
        data(player).putString(storyId, "completed");
        return true;
    }

    /** Number of side stories that have been started or completed by this player. */
    public static int startedCount(ServerPlayer player) {
        int count = 0;
        for (int floor = 1; floor <= 100; floor++) {
            for (AdditionalStoryCatalog.Story story : AdditionalStoryCatalog.forFloor(floor)) {
                if (get(player, story.id()) != State.NOT_STARTED) count++;
            }
        }
        return count;
    }

    /** Number of side stories completed through trusted server-side objective handlers. */
    public static int completedCount(ServerPlayer player) {
        int count = 0;
        for (int floor = 1; floor <= 100; floor++) {
            for (AdditionalStoryCatalog.Story story : AdditionalStoryCatalog.forFloor(floor)) {
                if (get(player, story.id()) == State.COMPLETED) count++;
            }
        }
        return count;
    }

    public static void sendStoryList(ServerPlayer player) {
        for (AdditionalStoryCatalog.Story story : AdditionalStoryCatalog.forFloor(FloorProgress.get(player))) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                story.title() + " [" + story.difficulty() + "] — " + get(player, story.id())));
        }
    }
}
