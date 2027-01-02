package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CampTerritoryProgressionTest {
    @Test
    void hasSevenTerritoryStagesFrom128To512() {
        assertEquals(7, CampTerritoryProgression.MAX_LEVEL);
        assertArrayEquals(new int[]{128, 160, 192, 256, 320, 384, 512},
            java.util.stream.IntStream.rangeClosed(1, 7)
                .map(CampTerritoryProgression::territorySize).toArray());
    }

    @Test
    void clampsInvalidLevelsAndStopsAtLegendary() {
        assertEquals(1, CampTerritoryProgression.clampLevel(0));
        assertEquals(7, CampTerritoryProgression.clampLevel(99));
        assertEquals(7, CampTerritoryProgression.nextLevel(7));
        assertFalse(CampTerritoryProgression.canUpgrade(7));
        assertTrue(CampTerritoryProgression.canUpgrade(6));
    }

    @Test
    void territoryExpandsSymmetricallyAroundItsOriginalCenter() {
        assertTrue(CampTerritoryProgression.contains(0, 0, -64, -64, 1));
        assertFalse(CampTerritoryProgression.contains(0, 0, 64, 0, 1));
        assertTrue(CampTerritoryProgression.contains(0, 0, 64, 0, 2));
        assertTrue(CampTerritoryProgression.newlyClaimed(0, 0, 64, 0, 1));
        assertFalse(CampTerritoryProgression.newlyClaimed(0, 0, 0, 0, 1));
    }
}
