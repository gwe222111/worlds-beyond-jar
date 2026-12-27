package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Server-owned per-player patron selection and Divine Path progress. */
public final class DivineProgress {
    private static final String DATA_KEY = "WorldsBeyondDivinePath";
    private static final String PATRON_KEY = "Patron";
    private static final String FAVOR_KEY = "Favor";
    private static final String POINTS_KEY = "Points";

    private DivineProgress() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(DATA_KEY)) root.put(DATA_KEY, new CompoundTag());
        return root.getCompound(DATA_KEY);
    }

    public static String getPatron(ServerPlayer player) {
        return data(player).getString(PATRON_KEY);
    }

    public static boolean hasPatron(ServerPlayer player) {
        return !getPatron(player).isBlank()
            && DivineCatalog.byId(getPatron(player)) != null;
    }

    /** The first choice is permanent for now; a respec mechanic may be added later. */
    public static boolean choosePatron(ServerPlayer player, String deityId) {
        if (hasPatron(player) || DivineCatalog.byId(deityId) == null) return false;
        data(player).putString(PATRON_KEY, deityId);
        return true;
    }

    public static int getFavor(ServerPlayer player) {
        return data(player).getInt(FAVOR_KEY);
    }

    /** Favor is awarded only by trusted server-side gameplay events. */
    public static void addFavor(ServerPlayer player, int amount) {
        if (amount <= 0 || !hasPatron(player)) return;
        CompoundTag tag = data(player);
        int oldFavor = tag.getInt(FAVOR_KEY);
        int newFavor = Math.min(10000, oldFavor + amount);
        tag.putInt(FAVOR_KEY, newFavor);
        int oldMilestones = oldFavor / 100;
        int newMilestones = newFavor / 100;
        if (newMilestones > oldMilestones) {
            int points = Math.min(100, tag.getInt(POINTS_KEY) + newMilestones - oldMilestones);
            tag.putInt(POINTS_KEY, points);
        }
    }

    /**
     * Divine Path has its own progression track, independent from talent-book
     * ranks. Favor is the path's lifetime progression currency; every 250
     * favor advances one path level, up to level 40.
     */
    public static int getPathLevel(ServerPlayer player) {
        return Math.min(40, 1 + Math.max(0, getFavor(player)) / 250);
    }

    public static int getFavorIntoPathLevel(ServerPlayer player) {
        return getPathLevel(player) >= 40 ? 0 : Math.max(0, getFavor(player)) % 250;
    }

    public static int getFavorForNextPathLevel(ServerPlayer player) {
        return getPathLevel(player) >= 40 ? 0 : 250;
    }

    /** Grants maximum Divine Path progression for operator testing. */
    public static void setMaxProgress(ServerPlayer player) {
        CompoundTag tag = data(player);
        tag.putInt(FAVOR_KEY, 10000);
        tag.putInt(POINTS_KEY, 10000);
    }

    public static int getPoints(ServerPlayer player) {
        return data(player).getInt(POINTS_KEY);
    }

    public static void addPoints(ServerPlayer player, int amount) {
        if (amount > 0) data(player).putInt(POINTS_KEY,
            Math.min(10000, getPoints(player) + amount));
    }

    /** Spend skill points only after the server validates a node and its prerequisites. */
    public static boolean spendPoints(ServerPlayer player, int amount) {
        if (amount <= 0 || getPoints(player) < amount) return false;
        data(player).putInt(POINTS_KEY, getPoints(player) - amount);
        return true;
    }
}
