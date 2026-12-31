package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakConditionDataTest {
    @Test
    void conditionValuesAreClampedAndConditionIsReadable() {
        CloakConditionData.State state = new CloakConditionData.State(
            140, -3, 250, 9, -1, true);
        assertEquals(100, state.wear());
        assertEquals(0, state.wetness());
        assertEquals(100, state.dirt());
        assertEquals(3, state.reinforcement());
        assertEquals(0, state.waterproofing());
        assertEquals(0, state.conditionPercent());
        assertTrue(state.hoodRaised());
    }

    @Test
    void maintenanceLevelsStopAtThree() {
        assertEquals(1, CloakConditionData.nextUpgradeLevel(0, 3));
        assertEquals(3, CloakConditionData.nextUpgradeLevel(2, 3));
        assertEquals(3, CloakConditionData.nextUpgradeLevel(3, 3));
    }

    @Test
    void repairCannotMakeWearNegative() {
        assertEquals(65, CloakConditionData.repairWear(100, 35));
        assertEquals(0, CloakConditionData.repairWear(20, 35));
        assertEquals(100, CloakConditionData.repairWear(100, -5));
    }

    @Test
    void materialStylesGiveDifferentTravelProperties() {
        var winter = CloakConditionData.weatherStats("winter_cloak", CloakConditionData.State.DEFAULT);
        var silk = CloakConditionData.weatherStats("silk_cloak", CloakConditionData.State.DEFAULT);
        assertTrue(winter.windProtection() > silk.windProtection());
        assertTrue(silk.breathability() > winter.breathability());
        assertTrue(silk.silence() > winter.silence());
    }

    @Test
    void highDirtResistanceSlowsTravelSoiling() {
        assertEquals(1, CloakConditionData.dirtGainForResistance(100));
        assertEquals(2, CloakConditionData.dirtGainForResistance(50));
        assertEquals(3, CloakConditionData.dirtGainForResistance(10));
    }

    @Test
    void quietFabricProvidesABoundedSneakingDetectionBonus() {
        assertEquals(1.0D, CloakConditionData.detectionRangeMultiplier(0), 0.0001D);
        assertEquals(0.75D, CloakConditionData.detectionRangeMultiplier(100), 0.0001D);
        assertEquals(0.75D, CloakConditionData.detectionRangeMultiplier(140), 0.0001D);
        assertEquals(1.0D, CloakConditionData.detectionRangeMultiplier(-10), 0.0001D);
    }

    @Test
    void hoodAndUpgradesImproveWindAndMoistureProtection() {
        var base = CloakConditionData.weatherStats("traveler_cloak", CloakConditionData.State.DEFAULT);
        var improved = CloakConditionData.weatherStats("traveler_cloak",
            new CloakConditionData.State(0, 0, 0, 2, 2, true));
        assertTrue(improved.windProtection() > base.windProtection());
        assertTrue(improved.moistureResistance() > base.moistureResistance());
    }
}
