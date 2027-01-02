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
    void resolvesAllNineIronSpellsSchoolsAndCompatibleAddonMaterials() {
        assertEquals("fire", DungeonsCombatHandleRules.bySourceItem("minecraft:blaze_rod").element());
        assertEquals("ice", DungeonsCombatHandleRules.bySourceItem("irons_spellbooks:frozen_bone").element());
        assertEquals("lightning", DungeonsCombatHandleRules.bySourceItem("irons_spellbooks:lightning_bottle").element());
        assertEquals("holy", DungeonsCombatHandleRules.bySourceItem("irons_spellbooks:divine_pearl").element());
        assertEquals("blood", DungeonsCombatHandleRules.bySourceItem("irons_spellbooks:blood_vial").element());
        assertEquals("ender", DungeonsCombatHandleRules.bySourceItem("minecraft:ender_pearl").element());
        assertEquals("evocation", DungeonsCombatHandleRules.bySourceItem("minecraft:emerald").element());
        assertEquals("void", DungeonsCombatHandleRules.bySourceItem("minecraft:echo_shard").element());
        assertEquals("poison", DungeonsCombatHandleRules.bySourceItem("minecraft:poisonous_potato").element());
        assertEquals("nature", DungeonsCombatHandleRules.bySourceItem("botania:manasteel_ingot").element());
        assertEquals("radiance", DungeonsCombatHandleRules.bySourceItem("extrabotany:photonium_ingot").element());
        assertEquals("fire", DungeonsCombatHandleRules.bySourceItem("eternal_tales:pyronzyte_ingot").element());
        assertNull(DungeonsCombatHandleRules.bySourceItem("minecraft:diamond"));
    }

    @Test
    void everyInlayHasARegisteredModAndPositiveDamageScaling() {
        assertEquals(17, DungeonsCombatHandleRules.allGrips().size());
        assertTrue(DungeonsCombatHandleRules.allGrips().stream()
            .allMatch(grip -> grip.requiredMod() != null && !grip.requiredMod().isBlank()
                && grip.damageScale() > 0.0F && grip.damageScale() <= 0.20F));
    }
}
