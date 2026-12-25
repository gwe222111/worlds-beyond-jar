package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class FloorTerrainProfilesTest {
    @Test
    void floorSeedsAreStableAndDistinct() {
        long worldSeed = 123456789L;
        for (int floor = 1; floor <= 100; floor++) {
            assertEquals(
                FloorTerrainProfiles.seedForFloor(worldSeed, floor),
                FloorTerrainProfiles.seedForFloor(worldSeed, floor),
                "seed must be stable for floor " + floor
            );
            if (floor < 100) {
                assertNotEquals(
                    FloorTerrainProfiles.seedForFloor(worldSeed, floor),
                    FloorTerrainProfiles.seedForFloor(worldSeed, floor + 1),
                    "neighboring floors should not share a seed"
                );
            }
        }
    }

    @Test
    void everyFloorHasACompleteProfileAndDistinctZoneVariation() {
        for (int floor = 1; floor <= 100; floor++) {
            Map<String, Double> weights = FloorTerrainProfiles.weightsForFloor(floor);
            assertEquals(FloorTerrainProfiles.regionIds().size(), weights.size());
            assertTrue(weights.keySet().containsAll(FloorTerrainProfiles.regionIds()));
            assertTrue(weights.values().stream().allMatch(v -> v >= 0.0 && Double.isFinite(v)));
            assertTrue(weights.values().stream().anyMatch(v -> v > 0.0));
        }

        assertNotEquals(
            FloorTerrainProfiles.weightsForFloor(1),
            FloorTerrainProfiles.weightsForFloor(2),
            "floors in one zone still need their own regional balance"
        );
        assertNotEquals(
            FloorTerrainProfiles.weightsForFloor(11),
            FloorTerrainProfiles.weightsForFloor(12),
            "regional variation must continue in later zones"
        );
    }

    @Test
    void floorNumbersAreClampedToCampaignBounds() {
        assertEquals(
            FloorTerrainProfiles.seedForFloor(77L, 1),
            FloorTerrainProfiles.seedForFloor(77L, 0)
        );
        assertEquals(
            FloorTerrainProfiles.weightsForFloor(100),
            FloorTerrainProfiles.weightsForFloor(101)
        );
    }
}
