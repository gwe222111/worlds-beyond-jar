package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PotionBeltRulesTest {
    @Test
    void beltHasFourQuickUsePockets() {
        assertEquals(4, PotionBeltRules.POCKET_COUNT);
    }

    @Test
    void onlyPocketIndexesZeroThroughThreeAreValid() {
        assertFalse(PotionBeltRules.isValidPocket(-1));
        assertTrue(PotionBeltRules.isValidPocket(0));
        assertTrue(PotionBeltRules.isValidPocket(1));
        assertTrue(PotionBeltRules.isValidPocket(2));
        assertTrue(PotionBeltRules.isValidPocket(3));
        assertFalse(PotionBeltRules.isValidPocket(4));
    }
}
