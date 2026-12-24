package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Persistent unlocks and progression for specialized talent books. */
public final class PlayerTalentProgress {
    private static final String ROOT = "WorldsBeyondTalents";
    private PlayerTalentProgress() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, CompoundTag.TAG_COMPOUND)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }

    public static boolean isUnlocked(ServerPlayer player, String bookId) {
        return data(player).getBoolean(bookId);
    }

    public static boolean unlock(ServerPlayer player, String bookId, int requiredRankIndex,
                                 boolean storyCompleted) {
        if (bookId == null || bookId.isBlank() || !storyCompleted) return false;
        int rank = rankIndex(PlayerQuestProgress.getRank(player));
        if (rank < requiredRankIndex || isUnlocked(player, bookId)) return false;
        data(player).putBoolean(bookId, true);
        return true;
    }

    public static boolean hasStoryChapter(ServerPlayer player, String chapterId) {
        return data(player).getBoolean("story_" + chapterId);
    }

    /** Called only by trusted server-side story quest completion handlers. */
    public static void markStoryChapter(ServerPlayer player, String chapterId) {
        if (chapterId != null && !chapterId.isBlank()) data(player).putBoolean("story_" + chapterId, true);
    }

    private static int rankIndex(String rank) {
        return switch (rank) {
            case "D" -> 1;
            case "C" -> 2;
            case "B" -> 3;
            case "A" -> 4;
            case "S" -> 5;
            default -> 0;
        };
    }
}
