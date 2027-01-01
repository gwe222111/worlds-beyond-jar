package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DivineQuestSystemTest {
    @Test
    void aFreshSaveCanRollItsFirstOfferOnDayZero() {
        assertTrue(DivineQuestSystem.shouldRollDailyOffer(false, 0L, 0L));
        assertFalse(DivineQuestSystem.shouldRollDailyOffer(true, 0L, 0L));
        assertTrue(DivineQuestSystem.shouldRollDailyOffer(true, 0L, 1L));
        assertTrue(DivineQuestSystem.shouldRollDailyOffer(true, 7L, 6L));
    }

    @Test
    void acceptedContractsExpireAfterThreeFullInGameDays() {
        assertFalse(DivineQuestSystem.hasContractExpired(10L, 10L));
        assertFalse(DivineQuestSystem.hasContractExpired(10L, 11L));
        assertFalse(DivineQuestSystem.hasContractExpired(10L, 12L));
        assertTrue(DivineQuestSystem.hasContractExpired(10L, 13L));
        assertTrue(DivineQuestSystem.hasContractExpired(10L, 20L));
        assertFalse(DivineQuestSystem.hasContractExpired(10L, 9L),
            "A backwards day-time adjustment must not expire a contract");
        assertEquals(3L, DivineQuestSystem.CONTRACT_DURATION_DAYS);
    }

    @Test
    void everyPatronContractHasAUniqueIdAndPositiveProgressTarget() {
        Set<String> ids = new HashSet<>();
        for (DivineQuestSystem.Contract contract : DivineQuestSystem.allContracts()) {
            assertTrue(ids.add(contract.id()), "Duplicate patron contract ID: " + contract.id());
            assertTrue(contract.requiredProgress() > 0,
                "Contract must require at least one objective step: " + contract.id());
            assertTrue(contract.favorReward() > 0,
                "Contract must reward favor: " + contract.id());
        }
        assertEquals(4, ids.size());
    }

    @Test
    void contractsUnlockAtTheirIntendedPlayerLevelMilestones() {
        var contracts = DivineQuestSystem.allContracts();
        assertEquals(1, contracts.get(0).minLevel());
        assertEquals(40, contracts.get(1).minLevel());
        assertEquals(80, contracts.get(2).minLevel());
        assertEquals(120, contracts.get(3).minLevel());
    }
}
