package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DungeonsCombatHandleRulesTest {
    @Test
    void exposesOneShapedHandleProfileForEveryExistingWeaponCategory() {
        assertEquals(33, WeaponDurabilitySystem.weaponTypeCount());
        assertTrue(DungeonsCombatHandleRules.matchesHandleProfile(
            "dungeons_and_combat:dagger", "dagger"));
        assertTrue(DungeonsCombatHandleRules.matchesHandleProfile(
            "dungeons_and_combat:crossbow", "crossbow"));
        assertTrue(DungeonsCombatHandleRules.matchesHandleProfile(
            "dungeons_and_combat:greatsword", "greatsword"));
        assertFalse(DungeonsCombatHandleRules.matchesHandleProfile(
            "dungeons_and_combat:dagger", "knife"));
    }

    @Test
    void preservesLegacyGenericHandleCompatibility() {
        assertTrue(DungeonsCombatHandleRules.matchesHandleProfile(
            "dungeons_and_combat:bronze_sword", ""));
    }

    @Test
    void resolvesOptionalMagicMaterialsToTheirElementProfiles() {
        assertEquals("ice", DungeonsCombatHandleRules
            .bySourceItem("irons_spellbooks:frozen_bone").element());
        assertEquals("nature", DungeonsCombatHandleRules
            .bySourceItem("botania:manasteel_ingot").element());
        assertEquals("radiance", DungeonsCombatHandleRules
            .bySourceItem("extrabotany:photonium_ingot").element());
        assertEquals("fire", DungeonsCombatHandleRules
            .bySourceItem("eternal_tales:pyronzyte_ingot").element());
        assertNull(DungeonsCombatHandleRules.bySourceItem("minecraft:diamond"));
    }

    @Test
    void everyInlayHasARegisteredModAndPositiveDamageScaling() {
        assertEquals(16, DungeonsCombatHandleRules.allGrips().size());
        assertTrue(DungeonsCombatHandleRules.allGrips().stream()
            .allMatch(grip -> grip.requiredMod() != null && !grip.requiredMod().isBlank()
                && grip.damageScale() > 0.0F && grip.damageScale() <= 0.20F));
    }
}
