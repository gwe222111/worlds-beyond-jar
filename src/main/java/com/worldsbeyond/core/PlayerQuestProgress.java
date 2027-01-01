package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Locale;

/**
 * Persistent, server-authoritative player rank.
 * Rank progress comes from completed quests and boss defeats, and is separate
 * from the Divine Path's level, attribute points, patron and artifact progress.
 */
public final class PlayerQuestProgress {
    private static final String ROOT = "WorldsBeyondQuestProgress";
    private static final String PROGRESS = "Progress";
    private static final String COMPLETED = "Completed";

    // SS and SSS are intentionally omitted from the progression.
    private static final int[] THRESHOLDS = {0, 100, 250, 450, 700, 1000, 1400, 1900, 2500, 3200};
    private static final String[] RANKS = {"E", "D", "C", "B", "A", "S", "T", "U", "V", "W"};
    private static final String[] BOSS_ID_MARKERS = {
        "boss", "dragon", "wroughtnaut", "leviathan", "frostmaw", "yeti",
        "champion", "matriarch", "colossus", "devourer", "titan", "behemoth",
        "avatar", "overlord"
    };

    private PlayerQuestProgress() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, CompoundTag.TAG_COMPOUND)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }

    public static int getProgress(ServerPlayer player) {
        return Math.max(0, Math.min(maxProgress(), data(player).getInt(PROGRESS)));
    }

    public static int maxProgress() {
        return THRESHOLDS[THRESHOLDS.length - 1];
    }

    public static List<String> rankNames() {
        return List.of(RANKS);
    }

    /** Returns -1 for an unknown rank. Input is case-insensitive. */
    public static int getRankIndex(String rank) {
        if (rank == null) return -1;
        String normalized = rank.trim().toUpperCase(Locale.ROOT);
        for (int i = 0; i < RANKS.length; i++) {
            if (RANKS[i].equals(normalized)) return i;
        }
        return -1;
    }

    /** Progress threshold at which a rank begins, or -1 for an unknown rank. */
    public static int getRankThreshold(String rank) {
        int index = getRankIndex(rank);
        return index < 0 ? -1 : THRESHOLDS[index];
    }

    /** Pure boundary helper shared with the rank progression tests. */
    public static String rankAtProgress(int progress) {
        return RANKS[rankIndex(progress)];
    }

    public static String getRank(ServerPlayer player) {
        return rankAtProgress(getProgress(player));
    }

    /** Percentage through the current rank, from 0 to 100. Rank W is capped. */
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

    /**
     * Every hostile mob killed by a player grants rank progress.
     * Named bosses and elite mobs retain their larger health/player-level-scaled reward.
     */
    public static int rewardMobKill(ServerPlayer player, LivingEntity defeated) {
        if (player == null || defeated == null) return 0;
        ResourceLocation entityKey = ForgeRegistries.ENTITY_TYPES.getKey(defeated.getType());
        String entityId = entityKey == null ? "" : entityKey.toString().toLowerCase(Locale.ROOT);
        boolean namedBoss = false;
        for (String marker : BOSS_ID_MARKERS) {
            if (entityId.contains(marker)) {
                namedBoss = true;
                break;
            }
        }

        boolean hostile = defeated instanceof Enemy;
        boolean elite = namedBoss || defeated.getMaxHealth() >= 80.0F;
        if (!isRewardEligibleMob(hostile, namedBoss, defeated.getMaxHealth())) return 0;

        int reward = calculateMobKillReward(
            defeated.getMaxHealth(), Math.max(1, player.experienceLevel), elite);
        addProgress(player, reward);
        return reward;
    }

    /**
     * Includes modded mobs implementing Minecraft's Enemy interface, registered boss IDs,
     * and oversized elite creatures that do not implement Enemy.
     */
    public static boolean isRewardEligibleMob(boolean hostile, boolean namedBoss, float maxHealth) {
        return hostile || namedBoss || maxHealth >= 80.0F;
    }

    public static boolean isRewardEligibleMob(LivingEntity defeated) {
        if (defeated == null) return false;
        ResourceLocation entityKey = ForgeRegistries.ENTITY_TYPES.getKey(defeated.getType());
        String entityId = entityKey == null ? "" : entityKey.toString().toLowerCase(Locale.ROOT);
        boolean namedBoss = false;
        for (String marker : BOSS_ID_MARKERS) {
            if (entityId.contains(marker)) {
                namedBoss = true;
                break;
            }
        }
        return isRewardEligibleMob(defeated instanceof Enemy, namedBoss, defeated.getMaxHealth());
    }

    /** Pure reward calculation: ordinary hostile mobs give 1–3, bosses/elites give a larger bounty. */
    public static int calculateMobKillReward(float maxHealth, int playerLevel, boolean bossOrElite) {
        if (bossOrElite) {
            int healthReward = (int) Math.ceil(Math.sqrt(Math.max(1.0F, maxHealth)));
            return Math.min(250, 15 + Math.max(1, playerLevel) + Math.min(135, healthReward));
        }

        int reward = 1;
        if (maxHealth >= 30.0F) reward++;
        if (playerLevel >= 25) reward++;
        return Math.min(3, reward);
    }

    /** Legacy method name retained for older integrations. */
    public static int rewardBossKill(ServerPlayer player, LivingEntity defeated) {
        return rewardMobKill(player, defeated);
    }

    /** Administrative rank override. Does not reset any other player progression. */
    public static boolean setRank(ServerPlayer player, String rank) {
        int index = getRankIndex(rank);
        if (index < 0) return false;
        data(player).putInt(PROGRESS, THRESHOLDS[index]);
        return true;
    }

    /** Legacy helper retained for commands or integrations that still request rank S. */
    public static void setRankS(ServerPlayer player) {
        setRank(player, "S");
    }

    /** Saturating rank arithmetic avoids int overflow from oversized reward sources. */
    static int cappedProgress(int current, int amount) {
        long safeCurrent = Math.max(0L, Math.min(maxProgress(), (long) current));
        if (amount <= 0) return (int) safeCurrent;
        return (int) Math.min(maxProgress(), safeCurrent + (long) amount);
    }

    public static void addProgress(ServerPlayer player, int amount) {
        if (amount <= 0) return;
        int oldRank = rankIndex(getProgress(player));
        CompoundTag tag = data(player);
        tag.putInt(PROGRESS, cappedProgress(getProgress(player), amount));
        int newRank = rankIndex(getProgress(player));
        if (newRank > oldRank) {
            player.sendSystemMessage(Component.literal(
                "Ранг повышен: " + RANKS[oldRank] + " → " + RANKS[newRank] + "! "
                    + getProgressText(player)));
        }
    }

    public static String getProgressText(ServerPlayer player) {
        int progress = getProgress(player);
        int rank = rankIndex(progress);
        if (rank == RANKS.length - 1) {
            return "Ранг W — максимальный ранг (" + progress + "/" + maxProgress() + ").";
        }
        int nextThreshold = THRESHOLDS[rank + 1];
        return "Ранг " + RANKS[rank] + " — " + getRankPercent(player) + "% до "
            + RANKS[rank + 1] + " (" + progress + "/" + nextThreshold + " опыта).";
    }

    private static int rankIndex(int progress) {
        int bounded = Math.max(0, Math.min(maxProgress(), progress));
        int rank = 0;
        for (int i = 1; i < THRESHOLDS.length; i++) {
            if (bounded >= THRESHOLDS[i]) rank = i;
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
