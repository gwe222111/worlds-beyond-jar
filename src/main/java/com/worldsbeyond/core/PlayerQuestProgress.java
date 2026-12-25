package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Persistent, server-authoritative player quest rank.
 * Progress is separate from quest difficulty: completing harder contracts
 * grants more progress, while divine contracts modify the current rank bar.
 */
public final class PlayerQuestProgress {
    private static final String ROOT = "WorldsBeyondQuestProgress";
    private static final String PROGRESS = "Progress";
    private static final String COMPLETED = "Completed";

    private static final int[] THRESHOLDS = {0, 100, 250, 450, 700, 1000};
    private static final String[] RANKS = {"E", "D", "C", "B", "A", "S"};

    private PlayerQuestProgress() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, CompoundTag.TAG_COMPOUND)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }

    public static int getProgress(ServerPlayer player) {
        return Math.max(0, data(player).getInt(PROGRESS));
    }

    public static String getRank(ServerPlayer player) {
        int progress = getProgress(player);
        int rank = 0;
        for (int i = 1; i < THRESHOLDS.length; i++) {
            if (progress >= THRESHOLDS[i]) rank = i;
            else break;
        }
        return RANKS[rank];
    }

    /** Percentage through the current rank, from 0 to 100. Rank S is capped. */
    public static int getRankPercent(ServerPlayer player) {
        int progress = getProgress(player);
        int rank = rankIndex(progress);
        if (rank == RANKS.length - 1) return 100;
        int start = THRESHOLDS[rank];
        int span = THRESHOLDS[rank + 1] - start;
        return Math.max(0, Math.min(100, (progress - start) * 100 / span));
    }

    /** Only call from trusted server-side quest completion logic. */
    public static boolean completeQuest(ServerPlayer player, String questId) {
        if (questId == null || questId.isBlank()) return false;
        CompoundTag tag = data(player);
        CompoundTag completed = tag.getCompound(COMPLETED);
        if (completed.getBoolean(questId)) return false;
        QuestCatalog.Quest quest = QuestCatalog.byId(questId);
        if (quest == null) return false;
        completed.putBoolean(questId, true);
        tag.put(COMPLETED, completed);
        addProgress(player, pointsFor(quest.rank()));
        return true;
    }

    /** Divine patron quest reward: +10 percentage points on the current rank bar. */
    public static void rewardDivineQuest(ServerPlayer player) {
        int rank = rankIndex(getProgress(player));
        if (rank >= RANKS.length - 1) return;
        int barSize = THRESHOLDS[rank + 1] - THRESHOLDS[rank];
        addProgress(player, Math.max(1, (int) Math.ceil(barSize * 0.10D)));
    }

    /** Divine quest failure penalty: remove 10 percentage points from the current rank bar. */
    public static void penalizeDivineQuest(ServerPlayer player) {
        int rank = rankIndex(getProgress(player));
        if (rank >= RANKS.length - 1) return;
        int barSize = THRESHOLDS[rank + 1] - THRESHOLDS[rank];
        CompoundTag tag = data(player);
        tag.putInt(PROGRESS, Math.max(THRESHOLDS[rank],
            getProgress(player) - Math.max(1, (int) Math.ceil(barSize * 0.10D))));
    }

    /** Administrative rank override; S is the maximum rank. */
    public static void setRankS(ServerPlayer player) {
        CompoundTag tag = data(player);
        tag.putInt(PROGRESS, THRESHOLDS[THRESHOLDS.length - 1]);
    }

    public static void addProgress(ServerPlayer player, int amount) {
        if (amount <= 0) return;
        CompoundTag tag = data(player);
        tag.putInt(PROGRESS, Math.min(THRESHOLDS[THRESHOLDS.length - 1],
            getProgress(player) + amount));
    }

    public static String getProgressText(ServerPlayer player) {
        return "Ранг " + getRank(player) + " — " + getRankPercent(player) + "%";
    }

    private static int rankIndex(int progress) {
        int rank = 0;
        for (int i = 1; i < THRESHOLDS.length; i++) {
            if (progress >= THRESHOLDS[i]) rank = i;
            else break;
        }
        return rank;
    }

    private static int pointsFor(QuestCatalog.Rank rank) {
        return switch (rank) {
            case E -> 20;
            case D -> 35;
            case C -> 50;
            case B -> 70;
            case A -> 90;
            case S -> 120;
        };
    }
}
