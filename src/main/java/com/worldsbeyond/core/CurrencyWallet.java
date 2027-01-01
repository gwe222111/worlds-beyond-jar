package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

import java.util.Locale;

/** Server-authoritative balances stored in player data, with exact physical-coin transfers. */
public final class CurrencyWallet {
    private static final String ROOT = "WorldsBeyondWallet";
    private static final String BRONZE = "Bronze";
    private static final String SILVER = "Silver";
    private static final String GOLD = "Gold";
    public static final int MAX_COMMAND_TRANSFER = 1_000_000;

    private CurrencyWallet() {}

    public static long get(ServerPlayer player, Coin coin) {
        return CurrencyWalletRules.safeBalance(wallet(player).getLong(key(coin)));
    }

    public static void add(ServerPlayer player, Coin coin, long amount) {
        if (player == null || coin == null || amount <= 0L) return;
        CompoundTag tag = wallet(player);
        tag.putLong(key(coin), CurrencyWalletRules.saturatingAdd(tag.getLong(key(coin)), amount));
    }

    public static boolean spend(ServerPlayer player, Coin coin, long amount) {
        if (player == null || coin == null) return false;
        CompoundTag tag = wallet(player);
        long current = CurrencyWalletRules.safeBalance(tag.getLong(key(coin)));
        if (!CurrencyWalletRules.canWithdraw(current, amount)) return false;
        tag.putLong(key(coin), CurrencyWalletRules.afterWithdraw(current, amount));
        return true;
    }

    /** Deposit matching physical coins from every inventory slot into the same wallet denomination. */
    public static int depositItems(ServerPlayer player, Coin coin, int requested) {
        if (player == null || coin == null || requested <= 0) return 0;
        int limit = CurrencyWalletRules.maximumDeposit(get(player, coin),
            Math.min(requested, MAX_COMMAND_TRANSFER));
        if (limit <= 0) return 0;

        Item item = coin.item().get();
        Inventory inventory = player.getInventory();
        int remaining = limit;
        int deposited = 0;
        for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !stack.is(item)) continue;
            int moved = Math.min(remaining, stack.getCount());
            stack.shrink(moved);
            if (stack.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
            deposited += moved;
            remaining -= moved;
        }

        if (deposited > 0) add(player, coin, deposited);
        return deposited;
    }

    /**
     * Withdraw physical coins. If the inventory is full, remaining coin stacks
     * are dropped at the player's feet rather than lost after wallet deduction.
     */
    public static int withdrawItems(ServerPlayer player, Coin coin, int requested) {
        if (player == null || coin == null || requested <= 0
            || requested > MAX_COMMAND_TRANSFER || !spend(player, coin, requested)) {
            return 0;
        }

        Inventory inventory = player.getInventory();
        Item item = coin.item().get();
        int remaining = requested;
        while (remaining > 0) {
            int amount = Math.min(remaining, item.getMaxStackSize());
            ItemStack payout = new ItemStack(item, amount);
            if (!inventory.add(payout) && !payout.isEmpty()) {
                player.drop(payout, false);
            }
            remaining -= amount;
        }
        return requested;
    }

    /** Pays the midpoint of the coin ranges attached to a quest rank. */
    public static CoinPayout rewardForQuestRank(ServerPlayer player, QuestCatalog.Rank rank) {
        if (player == null || rank == null) return CoinPayout.EMPTY;
        long bronze = CurrencyWalletRules.midpointInclusive(rank.bronzeMin, rank.bronzeMax);
        long silver = CurrencyWalletRules.midpointInclusive(rank.silverMin, rank.silverMax);
        long gold = CurrencyWalletRules.midpointInclusive(rank.goldMin, rank.goldMax);
        add(player, Coin.BRONZE, bronze);
        add(player, Coin.SILVER, silver);
        add(player, Coin.GOLD, gold);
        return new CoinPayout(bronze, silver, gold);
    }

    public record CoinPayout(long bronze, long silver, long gold) {
        public static final CoinPayout EMPTY = new CoinPayout(0L, 0L, 0L);

        public String describe() {
            java.util.List<String> values = new java.util.ArrayList<>();
            if (bronze > 0) values.add(bronze + " бронзовых");
            if (silver > 0) values.add(silver + " серебряных");
            if (gold > 0) values.add(gold + " золотых");
            return values.isEmpty() ? "нет" : String.join(", ", values);
        }
    }

    public static String describe(ServerPlayer player) {
        return "Кошелёк: бронза " + get(player, Coin.BRONZE)
            + " | серебро " + get(player, Coin.SILVER)
            + " | золото " + get(player, Coin.GOLD)
            + ". Команды: /worldsbeyond wallet deposit <bronze|silver|gold> [количество]; "
            + "/worldsbeyond wallet withdraw <bronze|silver|gold> <количество>.";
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
        BRONZE("bronze", "бронзовых", WorldsBeyondItems.BRONZE_COIN),
        SILVER("silver", "серебряных", WorldsBeyondItems.SILVER_COIN),
        GOLD("gold", "золотых", WorldsBeyondItems.GOLD_COIN);

        private final String id;
        private final String displayName;
        private final RegistryObject<Item> item;

        Coin(String id, String displayName, RegistryObject<Item> item) {
            this.id = id;
            this.displayName = displayName;
            this.item = item;
        }

        public String id() { return id; }
        public String displayName() { return displayName; }
        public RegistryObject<Item> item() { return item; }

        public static Coin byId(String id) {
            if (id == null) return null;
            String normalized = id.trim().toLowerCase(Locale.ROOT);
            for (Coin coin : values()) if (coin.id.equals(normalized)) return coin;
            return null;
        }
    }
}
