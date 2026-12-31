package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Server-authoritative balances stored in the player's persistent data. */
public final class CurrencyWallet {
    private static final String ROOT = "WorldsBeyondWallet";
    private static final String BRONZE = "Bronze";
    private static final String SILVER = "Silver";
    private static final String GOLD = "Gold";

    private CurrencyWallet() {}

    public static long get(ServerPlayer player, Coin coin) {
        return wallet(player).getLong(key(coin));
    }

    public static void add(ServerPlayer player, Coin coin, long amount) {
        if (amount <= 0) return;
        CompoundTag wallet = wallet(player);
        long current = wallet.getLong(key(coin));
        long next = current > Long.MAX_VALUE - amount ? Long.MAX_VALUE : current + amount;
        wallet.putLong(key(coin), next);
    }

    public static boolean spend(ServerPlayer player, Coin coin, long amount) {
        if (amount <= 0) return false;
        CompoundTag wallet = wallet(player);
        long current = wallet.getLong(key(coin));
        if (current < amount) return false;
        wallet.putLong(key(coin), current - amount);
        return true;
    }

    public static String describe(ServerPlayer player) {
        return "Кошелёк: бронза " + get(player, Coin.BRONZE)
            + " | серебро " + get(player, Coin.SILVER)
            + " | золото " + get(player, Coin.GOLD);
    }

    private static CompoundTag wallet(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT, CompoundTag.TAG_COMPOUND)) {
            data.put(ROOT, new CompoundTag());
        }
        return data.getCompound(ROOT);
    }

    private static String key(Coin coin) {
        return switch (coin) {
            case BRONZE -> BRONZE;
            case SILVER -> SILVER;
            case GOLD -> GOLD;
        };
    }

    public enum Coin {
        BRONZE, SILVER, GOLD
    }
}
