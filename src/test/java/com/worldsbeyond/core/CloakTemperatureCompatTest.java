package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakTemperatureCompatTest {
    @Test
    void negativeFreezingPointModifierIsAppliedForColdResistance() {
        assertTrue(CloakTemperatureCompat.shouldApplyModifier(-0.22D));
    }

    @Test
    void positiveHeatAndCombatModifiersAreApplied() {
        assertTrue(CloakTemperatureCompat.shouldApplyModifier(0.22D));
        assertTrue(CloakTemperatureCompat.shouldApplyModifier(1.25D));
    }

    @Test
    void zeroAndNonFiniteModifiersAreIgnored() {
        assertFalse(CloakTemperatureCompat.shouldApplyModifier(0.0D));
        assertFalse(CloakTemperatureCompat.shouldApplyModifier(-0.0D));
        assertFalse(CloakTemperatureCompat.shouldApplyModifier(Double.NaN));
        assertFalse(CloakTemperatureCompat.shouldApplyModifier(Double.POSITIVE_INFINITY));
        assertFalse(CloakTemperatureCompat.shouldApplyModifier(Double.NEGATIVE_INFINITY));
    }

    @Test
    void cloakSelectionScoreUsesBothThermalAndCombatProfiles() {
        double base = CloakTemperatureCompat.combinedProfileScore(
            new CloakThermalProfile.Resistance(0.10D, 0.10D),
            new CloakCombatProfile.Stats(0.20D, 0.40D, 0.00D));
        double strongerLining = CloakTemperatureCompat.combinedProfileScore(
            new CloakThermalProfile.Resistance(0.20D, 0.20D),
            new CloakCombatProfile.Stats(0.30D, 0.60D, 0.10D));
        assertTrue(strongerLining > base);
        assertEquals(Double.NEGATIVE_INFINITY,
            CloakTemperatureCompat.combinedProfileScore(null, new CloakCombatProfile.Stats(0, 0, 0)), 0.0D);
    }

}
