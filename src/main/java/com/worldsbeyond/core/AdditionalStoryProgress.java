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
        CompoundTag stories = data(player);
        String value = stories.getString(storyId);
        if (value.isBlank() && storyId != null && storyId.startsWith("world_story_")) {
            String legacyId = storyId.replaceFirst("^world_story_(\\d+)_", "floor_$1_");
            if (stories.contains(legacyId)) {
                value = stories.getString(legacyId);
                stories.putString(storyId, value);
                stories.remove(legacyId);
            }
        }
        return switch (value) {
            case "active" -> State.ACTIVE;
            case "completed" -> State.COMPLETED;
            default -> State.NOT_STARTED;
        };
    }

    public static boolean start(ServerPlayer player, String storyId) {
        AdditionalStoryCatalog.Story story = AdditionalStoryCatalog.byId(storyId);
        if (story == null) return false;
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
        CompoundTag stories = data(player);
        int count = 0;
        for (String storyId : stories.getAllKeys()) {
            String state = stories.getString(storyId);
            if ("active".equals(state) || "completed".equals(state)) count++;
        }
        return count;
    }

    /** Number of side stories completed through trusted server-side objective handlers. */
    public static int completedCount(ServerPlayer player) {
        CompoundTag stories = data(player);
        int count = 0;
        for (String storyId : stories.getAllKeys()) {
            if ("completed".equals(stories.getString(storyId))) count++;
        }
        return count;
    }

    public static void sendStoryList(ServerPlayer player) {
        for (AdditionalStoryCatalog.Story story : AdditionalStoryCatalog.all()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                story.title() + " [" + story.difficulty() + "] — " + get(player, story.id())));
        }
    }
}
