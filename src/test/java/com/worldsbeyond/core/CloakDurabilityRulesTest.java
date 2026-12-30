package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakDurabilityRulesTest {
    @Test
    void combatAndSleepWearUseTheAgreedCosts() {
        assertEquals(1, CloakDurabilityRules.COMBAT_WEAR);
        assertEquals(2, CloakDurabilityRules.SLEEP_WEAR);
    }

    @Test
    void damageCannotGoBelowZero() {
        assertEquals(99, CloakDurabilityRules.damage(100, 1));
        assertEquals(0, CloakDurabilityRules.damage(1, 2));
        assertEquals(0, CloakDurabilityRules.damage(-10, 1));
    }

    @Test
    void stringRepairRestoresTwentyFivePointsButNeverExceedsMaximum() {
        assertEquals(75, CloakDurabilityRules.repair(50, CloakDurabilityRules.STRING_REPAIR));
        assertEquals(100, CloakDurabilityRules.repair(95, CloakDurabilityRules.STRING_REPAIR));
    }

    @Test
    void brokenCloaksCannotBeUsedUntilRepaired() {
        assertTrue(CloakDurabilityRules.isUsable(1));
        assertFalse(CloakDurabilityRules.isUsable(0));
    }
}
