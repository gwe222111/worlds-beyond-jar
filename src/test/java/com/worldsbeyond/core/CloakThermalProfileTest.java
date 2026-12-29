package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakThermalProfileTest {
    @Test
    void allTwentySevenCloakDesignsHaveIndividualProfiles() {
        String[] paths = {
            "shadow_cloak", "mirage_cloak", "wayward_cloak", "dread_cloak",
            "inkblot_cloak", "eclipse_cloak", "raven_cloak", "ronin_cloak",
            "spider_cloak", "viper_cloak", "runic_cloak", "desert_wanderer_cloak",
            "horizon_cloak", "king_cloak", "crimson_king_cloak",
            "commander_cloak", "burgundy_commander_cloak", "knight_mantle",
            "silver_knight_mantle", "cowboy_cloak", "wizard_cloak", "elven_cloak",
            "ascetics_cloak", "shellguard_cloak", "zenith_cloak", "mentor_cloak",
            "traveler_cloak"
        };

        Set<CloakThermalProfile.Resistance> profiles = new HashSet<>();
        for (String path : paths) {
            CloakThermalProfile.Resistance resistance =
                CloakThermalProfile.forRegistryPath(path);
            assertNotNull(resistance, path);
            assertTrue(resistance.cold() <= 0.22D, path);
            assertTrue(resistance.heat() <= 0.22D, path);
            profiles.add(resistance);
        }
        assertEquals(27, profiles.size(), "Every cloak design must have its own profile");
    }

    @Test
    void namedCloakProfilesMatchTheirDesignAndTheme() {
        assertEquals(new CloakThermalProfile.Resistance(0.18D, 0.10D),
            CloakThermalProfile.forRegistryPath("shadow_cloak"));
        assertEquals(new CloakThermalProfile.Resistance(0.14D, 0.14D),
            CloakThermalProfile.forRegistryPath("mirage_cloak"));
        assertEquals(new CloakThermalProfile.Resistance(0.16D, 0.18D),
            CloakThermalProfile.forRegistryPath("wayward_cloak"));
        assertEquals(new CloakThermalProfile.Resistance(0.07D, 0.22D),
            CloakThermalProfile.forRegistryPath("dread_cloak"));
        assertEquals(new CloakThermalProfile.Resistance(0.05D, 0.22D),
            CloakThermalProfile.forRegistryPath("desert_wanderer_cloak"));
        assertEquals(new CloakThermalProfile.Resistance(0.22D, 0.11D),
            CloakThermalProfile.forRegistryPath("shellguard_cloak"));
        assertEquals(new CloakThermalProfile.Resistance(0.12D, 0.12D),
            CloakThermalProfile.forRegistryPath("traveler_cloak"));
    }

    @Test
    void compoundNamesAreResolvedBeforeTheirShorterTokens() {
        assertNotEquals(CloakThermalProfile.forRegistryPath("king_cloak"),
            CloakThermalProfile.forRegistryPath("crimson_king_cloak"));
        assertNotEquals(CloakThermalProfile.forRegistryPath("commander_cloak"),
            CloakThermalProfile.forRegistryPath("burgundy_commander_cloak"));
        assertNotEquals(CloakThermalProfile.forRegistryPath("knight_mantle"),
            CloakThermalProfile.forRegistryPath("silver_knight_mantle"));
    }

    @Test
    void glidingCloaksKeepTheProfileOfTheirBaseDesign() {
        assertEquals(CloakThermalProfile.forRegistryPath("shadow_cloak"),
            CloakThermalProfile.forRegistryPath("gliding_shadow_cloak"));
        assertEquals(CloakThermalProfile.forRegistryPath("desert_wanderer_cloak"),
            CloakThermalProfile.forRegistryPath("gliding_desert_wanderer_cloak"));
        assertEquals(CloakThermalProfile.forRegistryPath("mirage_cloak"),
            CloakThermalProfile.forRegistryPath("gliding_mirage_cloak"));
        assertTrue(CloakThermalProfile.isGlidingCloakPath("gliding_shadow_cloak"));
        assertTrue(CloakThermalProfile.isThermalCloakPath("gliding_shadow_cloak"));
        assertFalse(CloakThermalProfile.isWearableCloakPath("gliding_shadow_cloak"));
    }

    @Test
    void newLooksShareTheirBaseCloaksProfile() {
        // Shadow's four looks and Wayward's three looks are visual variants,
        // not separate thermal categories or separate equipment identities.
        assertEquals(CloakThermalProfile.forRegistryPath("shadow_cloak"),
            CloakThermalProfile.forRegistryPath("weathered_shadow_cloak"));
        assertEquals(CloakThermalProfile.forRegistryPath("wayward_cloak"),
            CloakThermalProfile.forRegistryPath("starstitch_wayward_cloak"));
    }

    @Test
    void accessoriesThatAreNotCloaksStayExcluded() {
        assertNull(CloakThermalProfile.forRegistryPath("kings_crown"));
        assertNull(CloakThermalProfile.forRegistryPath("dread_crown"));
        assertNull(CloakThermalProfile.forRegistryPath("cowboy_hat"));
        assertNull(CloakThermalProfile.forRegistryPath("wizards_hat"));
        assertNull(CloakThermalProfile.forRegistryPath("elven_crown"));
        assertNull(CloakThermalProfile.forRegistryPath("mentor_turban"));
        assertNull(CloakThermalProfile.forRegistryPath("drifters_scarf"));
        assertFalse(CloakThermalProfile.isWearableCloakPath("drifters_scarf"));
        assertFalse(CloakThermalProfile.isWearableCloakPath("mentor_turban"));
    }

    @Test
    void unknownCloaksGetOnlyModestFallbackProtection() {
        CloakThermalProfile.Resistance unknown =
            CloakThermalProfile.forRegistryPath("new_unlisted_cloak");
        assertEquals(new CloakThermalProfile.Resistance(0.10D, 0.10D), unknown);
    }

    @Test
    void accidentalKeywordMatchesDoNotGiveElementalBonuses() {
        assertEquals(new CloakThermalProfile.Resistance(0.10D, 0.10D),
            CloakThermalProfile.forRegistryPath("price_cloak"));
        assertEquals(new CloakThermalProfile.Resistance(0.10D, 0.10D),
            CloakThermalProfile.forRegistryPath("sunday_cloak"));
    }

    @Test
    void selectingMultipleEquippedCloaksNeverStacksTheirProtection() {
        CloakThermalProfile.Resistance cold = new CloakThermalProfile.Resistance(0.22D, 0.05D);
        CloakThermalProfile.Resistance hot = new CloakThermalProfile.Resistance(0.05D, 0.22D);
        CloakThermalProfile.Resistance mantle = new CloakThermalProfile.Resistance(0.08D, 0.08D);

        CloakThermalProfile.Resistance selected =
            CloakThermalProfile.strongestSingleProfile(List.of(cold, hot, mantle));

        assertEquals(cold, selected);
        assertEquals(0.27D, selected.cold() + selected.heat(), 0.0001D);
    }

    @Test
    void resistanceValuesAreClampedAndNanIsIgnored() {
        CloakThermalProfile.Resistance resistance =
            new CloakThermalProfile.Resistance(5.0D, -1.0D);
        assertEquals(0.22D, resistance.cold(), 0.0001D);
        assertEquals(0.0D, resistance.heat(), 0.0001D);

        CloakThermalProfile.Resistance invalid =
            new CloakThermalProfile.Resistance(Double.NaN, Double.POSITIVE_INFINITY);
        assertEquals(0.0D, invalid.cold(), 0.0001D);
        assertEquals(0.22D, invalid.heat(), 0.0001D);
    }
}
