package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DivineEquipmentSystemTest {

    @Test
    void interruptedRewardDeliveryOnlyRestoresMissingItems() {
        var expected = java.util.List.of("atlas_helmet", "atlas_chestplate",
            "atlas_leggings", "atlas_boots");

        assertEquals(expected, DivineEquipmentSystem.missingItemIds(expected, java.util.Set.of()));
        assertEquals(java.util.List.of("atlas_leggings", "atlas_boots"),
            DivineEquipmentSystem.missingItemIds(expected,
                java.util.Set.of("atlas_helmet", "atlas_chestplate")));
        assertTrue(DivineEquipmentSystem.missingItemIds(expected,
            java.util.Set.of("atlas_helmet", "atlas_chestplate", "atlas_leggings", "atlas_boots")).isEmpty());
    }

    @Test
    void blessingsRefreshTwicePerSecond() {
        assertTrue(DivineEquipmentSystem.shouldRefreshEffectsAtTick(0));
        assertTrue(DivineEquipmentSystem.shouldRefreshEffectsAtTick(10));
        assertTrue(DivineEquipmentSystem.shouldRefreshEffectsAtTick(20));
        assertFalse(DivineEquipmentSystem.shouldRefreshEffectsAtTick(9));
        assertFalse(DivineEquipmentSystem.shouldRefreshEffectsAtTick(19));
        assertFalse(DivineEquipmentSystem.shouldRefreshEffectsAtTick(-10));
    }

    @Test
    void blessingGracePeriodIsExactlyOneSecond() {
        assertEquals(20, DivineEquipmentSystem.EFFECT_DURATION_TICKS);
        assertEquals(10, DivineEquipmentSystem.EFFECT_REFRESH_INTERVAL_TICKS);
    }

    @Test
    void blessingStrengthChangesAtTheDocumentedLevels() {
        assertEquals(0, DivineEquipmentSystem.effectAmplifierForLevel(79));
        assertEquals(0, DivineEquipmentSystem.effectAmplifierForLevel(80));
        assertEquals(0, DivineEquipmentSystem.effectAmplifierForLevel(210));
        assertEquals(1, DivineEquipmentSystem.effectAmplifierForLevel(211));
        assertEquals(1, DivineEquipmentSystem.effectAmplifierForLevel(363));
        assertEquals(2, DivineEquipmentSystem.effectAmplifierForLevel(364));
        assertEquals(2, DivineEquipmentSystem.effectAmplifierForLevel(500));
    }

    @Test
    void blessingNeverWeakensOrShortensAnEqualOrStrongerExternalEffect() {
        assertTrue(DivineEquipmentSystem.shouldKeepCurrentEffect(2, 5_000, 1, 20));
        assertTrue(DivineEquipmentSystem.shouldKeepCurrentEffect(1, 100, 1, 20));
        assertFalse(DivineEquipmentSystem.shouldKeepCurrentEffect(0, 100, 1, 20));
        assertFalse(DivineEquipmentSystem.shouldKeepCurrentEffect(1, 10, 1, 20));
        assertTrue(DivineEquipmentSystem.shouldKeepCurrentEffect(2, 10, 1, 20));
    }
}
