package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrencyWalletRulesTest {
    @Test
    void negativeLegacyBalancesAreTreatedAsZero() {
        assertEquals(0L, CurrencyWalletRules.safeBalance(-100L));
        assertEquals(10L, CurrencyWalletRules.saturatingAdd(-100L, 10L));
    }

    @Test
    void additionSaturatesInsteadOfOverflowing() {
        assertEquals(Long.MAX_VALUE,
            CurrencyWalletRules.saturatingAdd(Long.MAX_VALUE - 3L, 10L));
        assertEquals(15L, CurrencyWalletRules.saturatingAdd(10L, 5L));
        assertEquals(10L, CurrencyWalletRules.saturatingAdd(10L, 0L));
    }

    @Test
    void rewardRangesUseAStableInclusiveMidpoint() {
        assertEquals(12L, CurrencyWalletRules.midpointInclusive(8, 16));
        assertEquals(2L, CurrencyWalletRules.midpointInclusive(1, 3));
        assertEquals(6L, CurrencyWalletRules.midpointInclusive(3, 8));
        assertEquals(0L, CurrencyWalletRules.midpointInclusive(0, 0));
        assertEquals(0L, CurrencyWalletRules.midpointInclusive(-5, -1));
    }

    @Test
    void depositsRespectAvailableWalletCapacityAndRequestedAmount() {
        assertEquals(5, CurrencyWalletRules.maximumDeposit(10L, 5));
        assertEquals(0, CurrencyWalletRules.maximumDeposit(10L, 0));
        assertEquals(0, CurrencyWalletRules.maximumDeposit(Long.MAX_VALUE, 1));
        assertEquals(7, CurrencyWalletRules.maximumDeposit(Long.MAX_VALUE - 7L, 99));
    }

    @Test
    void withdrawalCannotSpendMoreThanTheBalance() {
        assertTrue(CurrencyWalletRules.canWithdraw(12L, 12L));
        assertTrue(CurrencyWalletRules.canWithdraw(12L, 5L));
        assertFalse(CurrencyWalletRules.canWithdraw(4L, 5L));
        assertFalse(CurrencyWalletRules.canWithdraw(12L, 0L));
        assertFalse(CurrencyWalletRules.canWithdraw(12L, -1L));
    }

    @Test
    void withdrawingLeavesANonNegativeBalance() {
        assertEquals(5L, CurrencyWalletRules.afterWithdraw(10L, 5L));
        assertEquals(10L, CurrencyWalletRules.afterWithdraw(10L, 0L));
        assertEquals(10L, CurrencyWalletRules.afterWithdraw(10L, 11L));
        assertEquals(0L, CurrencyWalletRules.afterWithdraw(-2L, 1L));
    }
}
