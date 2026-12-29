package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CloakLiningDataTest {
    @Test
    void fabricQualityScalesTheLiningBonus() {
        CloakThermalProfile.Resistance result = CloakLiningData.withLining(
            new CloakThermalProfile.Resistance(0.18D, 0.10D),
            CloakLiningItem.Tier.TIDAL.ordinal(), 1.0F);

        assertEquals(0.285D, result.cold(), 0.0001D);
        assertEquals(0.128D, result.heat(), 0.0001D);
    }

    @Test
    void finalTemperatureBonusesRespectTheThirtyTwoPercentCap() {
        CloakThermalProfile.Resistance result = CloakLiningData.withLining(
            new CloakThermalProfile.Resistance(0.22D, 0.22D),
            CloakLiningItem.Tier.ICHOR.ordinal(), 1.0F);

        assertEquals(0.32D, result.cold(), 0.0001D);
        assertEquals(0.32D, result.heat(), 0.0001D);
    }
}
