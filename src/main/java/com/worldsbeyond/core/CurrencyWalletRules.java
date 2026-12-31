package com.worldsbeyond.core;

/** Pure overflow-safe arithmetic for physical coin <-> wallet transfers. */
public final class CurrencyWalletRules {
    private CurrencyWalletRules() {}

    public static long safeBalance(long balance) {
        return Math.max(0L, balance);
    }

    public static long saturatingAdd(long balance, long amount) {
        long current = safeBalance(balance);
        if (amount <= 0L) return current;
        return current > Long.MAX_VALUE - amount ? Long.MAX_VALUE : current + amount;
    }

    public static boolean canWithdraw(long balance, long requested) {
        return requested > 0L && safeBalance(balance) >= requested;
    }

    /** Maximum whole coins that can be credited without overflowing the wallet. */
    public static int maximumDeposit(long balance, int requested) {
        if (requested <= 0) return 0;
        long room = Long.MAX_VALUE - safeBalance(balance);
        return (int) Math.min((long) requested, room);
    }

    public static long afterWithdraw(long balance, long amount) {
        long current = safeBalance(balance);
        if (amount <= 0L || current < amount) return current;
        return current - amount;
    }
}
