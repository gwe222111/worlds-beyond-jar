package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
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
}
