package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SheathSpecializationRulesTest {
    @Test
    void mapsEveryNewSpecialAlloyToItsIntendedSheathEffect() {
        assertEquals("elemental_lightning",
            SheathSpecializationRules.specialTypeFor("worldsbeyond:sky_steel_ingot"));
        assertEquals("runic",
            SheathSpecializationRules.specialTypeFor("worldsbeyond:runic_iron_ingot"));
        assertEquals("cursed",
            SheathSpecializationRules.specialTypeFor("worldsbeyond:void_metal_ingot"));
        assertEquals("elemental_fire",
            SheathSpecializationRules.specialTypeFor("worldsbeyond:dragon_steel_ingot"));
        assertEquals("royal",
            SheathSpecializationRules.specialTypeFor("worldsbeyond:divine_metal_ingot"));
    }

    @Test
    void preservesExistingVanillaAnvilMaterialsAndRejectsUnknownItems() {
        assertEquals("runic", SheathSpecializationRules.specialTypeFor("minecraft:echo_shard"));
        assertEquals("cursed", SheathSpecializationRules.specialTypeFor("minecraft:wither_rose"));
        assertEquals("royal", SheathSpecializationRules.specialTypeFor("minecraft:gold_block"));
        assertEquals("elemental_ice", SheathSpecializationRules.specialTypeFor("minecraft:packed_ice"));
        assertEquals("elemental_nature", SheathSpecializationRules.specialTypeFor("minecraft:moss_block"));
        assertEquals("", SheathSpecializationRules.specialTypeFor("minecraft:stone"));
        assertEquals("", SheathSpecializationRules.specialTypeFor(null));
    }
}
