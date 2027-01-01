package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SheathReinforcementRulesTest {
    @Test
    void preservesThreeReinforcementTiersAndAddsAncientSteelAsTierTwoAlternative() {
        assertTrue(SheathReinforcementRules.accepts("minecraft:iron_ingot", 1));
        assertFalse(SheathReinforcementRules.accepts("worldsbeyond:sky_steel_ingot", 1));
        assertTrue(SheathReinforcementRules.accepts("minecraft:diamond", 2));
        assertTrue(SheathReinforcementRules.accepts("worldsbeyond:ancient_steel_ingot", 2));
        assertTrue(SheathReinforcementRules.accepts("minecraft:netherite_ingot", 3));
        assertFalse(SheathReinforcementRules.accepts("worldsbeyond:divine_metal_ingot", 3));
        assertFalse(SheathReinforcementRules.accepts("minecraft:diamond", 4));
    }

    @Test
    void experienceCostsRemainFourEightAndTwelveLevels() {
        assertEquals(4, SheathReinforcementRules.experienceCost(1));
        assertEquals(8, SheathReinforcementRules.experienceCost(2));
        assertEquals(12, SheathReinforcementRules.experienceCost(3));
        assertEquals(0, SheathReinforcementRules.experienceCost(4));
    }
}
