package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FloorSleepControllerTest {
    @Test
    void identifiesTheVanillaNightWindowAcrossDayBoundaries() {
        assertFalse(FloorSleepController.isNight(12_541L));
        assertTrue(FloorSleepController.isNight(12_542L));
        assertTrue(FloorSleepController.isNight(23_459L));
        assertFalse(FloorSleepController.isNight(23_460L));
        assertTrue(FloorSleepController.isNight(36_542L));
    }

    @Test
    void advancesTheWorldToTheNextDawn() {
        assertEquals(24_000L, FloorSleepController.nextMorning(23_000L));
        assertEquals(48_000L, FloorSleepController.nextMorning(36_000L));
        assertEquals(72_000L, FloorSleepController.nextMorning(71_999L));
    }

    @Test
    void respectsTheSleepingPercentageGameRule() {
        assertTrue(FloorSleepController.hasEnoughSleepingPlayers(4, 2, 50));
        assertFalse(FloorSleepController.hasEnoughSleepingPlayers(4, 1, 50));
        assertTrue(FloorSleepController.hasEnoughSleepingPlayers(4, 1, 0));
        assertFalse(FloorSleepController.hasEnoughSleepingPlayers(4, 4, 101));
        assertFalse(FloorSleepController.hasEnoughSleepingPlayers(0, 0, 0));
    }
}
