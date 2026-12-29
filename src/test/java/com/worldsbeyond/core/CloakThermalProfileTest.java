package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakThermalProfileTest {
    @Test
    void ordinaryCloaksGiveModestBalancedProtection() {
        CloakThermalProfile.Resistance resistance =
            CloakThermalProfile.forRegistryPath("traveler_cloak");
        assertEquals(0.12D, resistance.cold(), 0.0001D);
        assertEquals(0.12D, resistance.heat(), 0.0001D);
        assertEquals(-0.12D, resistance.freezingPointModifier(), 0.0001D);
        assertEquals(0.12D, resistance.burningPointModifier(), 0.0001D);
    }

    @Test
    void oneSidedMantlesGiveReducedProtection() {
        CloakThermalProfile.Resistance resistance =
            CloakThermalProfile.forRegistryPath("silver_knight_mantle");
        assertEquals(0.08D, resistance.cold(), 0.0001D);
        assertEquals(0.08D, resistance.heat(), 0.0001D);
    }

    @Test
    void coldThemedCloaksFavorColdProtection() {
        for (String path : new String[] {
            "frost_cloak", "glacier_cloak", "snowy_mantle", "arctic_cloak"
        }) {
            CloakThermalProfile.Resistance resistance =
                CloakThermalProfile.forRegistryPath(path);
            assertEquals(0.22D, resistance.cold(), 0.0001D, path);
            assertEquals(0.05D, resistance.heat(), 0.0001D, path);
        }
    }

    @Test
    void hotThemedCloaksFavorHeatProtection() {
        for (String path : new String[] {
            "desert_wanderer_cloak", "volcanic_cloak", "flame_mantle", "solar_cloak"
        }) {
            CloakThermalProfile.Resistance resistance =
                CloakThermalProfile.forRegistryPath(path);
            assertEquals(0.05D, resistance.cold(), 0.0001D, path);
            assertEquals(0.22D, resistance.heat(), 0.0001D, path);
        }
    }

    @Test
    void mirageCloakHasItsOwnBalancedProfile() {
        CloakThermalProfile.Resistance resistance =
            CloakThermalProfile.forRegistryPath("mirage_cloak");
        assertEquals(0.14D, resistance.cold(), 0.0001D);
        assertEquals(0.14D, resistance.heat(), 0.0001D);
    }

    @Test
    void themeDetectionUsesWholeTokensAndAvoidsAccidentalMatches() {
        CloakThermalProfile.Resistance price =
            CloakThermalProfile.forRegistryPath("price_cloak");
        CloakThermalProfile.Resistance sunday =
            CloakThermalProfile.forRegistryPath("sunday_cloak");
        assertEquals(0.12D, price.cold(), 0.0001D);
        assertEquals(0.12D, sunday.heat(), 0.0001D);
    }

    @Test
    void selectingMultipleEquippedCloaksNeverStacksTheirProtection() {
        CloakThermalProfile.Resistance cold =
            CloakThermalProfile.forRegistryPath("frost_cloak");
        CloakThermalProfile.Resistance hot =
            CloakThermalProfile.forRegistryPath("fire_cloak");
        CloakThermalProfile.Resistance mantle =
            CloakThermalProfile.forRegistryPath("silver_mantle");

        CloakThermalProfile.Resistance selected =
            CloakThermalProfile.strongestSingleProfile(List.of(cold, hot, mantle));

        assertEquals(0.22D, selected.cold(), 0.0001D);
        assertEquals(0.05D, selected.heat(), 0.0001D);
        assertEquals(0.27D, selected.cold() + selected.heat(), 0.0001D);
    }

    @Test
    void newNeutralCloaksKeepTheStandardProfile() {
        for (String path : new String[] {
            "ascetics_cloak", "shellguard_cloak", "zenith_cloak", "mentors_cloak"
        }) {
            CloakThermalProfile.Resistance resistance =
                CloakThermalProfile.forRegistryPath(path);
            assertEquals(0.12D, resistance.cold(), 0.0001D, path);
            assertEquals(0.12D, resistance.heat(), 0.0001D, path);
        }
    }

    @Test
    void glidingCloaksStayOutOfCuriosButRemainInTheThermalEcosystem() {
        String[] paths = {
            "gliding_shadow_cloak",
            "glider_traveler_cloak",
            "elytra_mirage_cloak",
            "winged_frost_cloak"
        };

        for (String path : paths) {
            assertTrue(CloakThermalProfile.isGlidingCloakPath(path), path);
            assertTrue(CloakThermalProfile.isThermalCloakPath(path), path);
            assertFalse(CloakThermalProfile.isWearableCloakPath(path), path);
            assertTrue(CloakThermalProfile.forRegistryPath(path) != null, path);
        }
    }

    @Test
    void glidingVariantsKeepTheirBaseCloaksElementalProfile() {
        CloakThermalProfile.Resistance glidingFrost =
            CloakThermalProfile.forRegistryPath("gliding_frost_cloak");
        CloakThermalProfile.Resistance glidingDesert =
            CloakThermalProfile.forRegistryPath("gliding_desert_wanderer_cloak");
        CloakThermalProfile.Resistance glidingMirage =
            CloakThermalProfile.forRegistryPath("gliding_mirage_cloak");

        assertEquals(0.22D, glidingFrost.cold(), 0.0001D);
        assertEquals(0.05D, glidingFrost.heat(), 0.0001D);
        assertEquals(0.05D, glidingDesert.cold(), 0.0001D);
        assertEquals(0.22D, glidingDesert.heat(), 0.0001D);
        assertEquals(0.14D, glidingMirage.cold(), 0.0001D);
        assertEquals(0.14D, glidingMirage.heat(), 0.0001D);
    }

    @Test
    void nonCloakFlightAccessoriesStayExcluded() {
        assertNull(CloakThermalProfile.forRegistryPath("winged_harness"));
        assertNull(CloakThermalProfile.forRegistryPath("elytra"));
        assertNull(CloakThermalProfile.forRegistryPath("kings_crown"));
        assertNull(CloakThermalProfile.forRegistryPath("drifters_scarf"));
        assertNull(CloakThermalProfile.forRegistryPath("mentor_turban"));
        assertFalse(CloakThermalProfile.isWearableCloakPath("drifters_scarf"));
        assertFalse(CloakThermalProfile.isWearableCloakPath("mentor_turban"));
        assertTrue(CloakThermalProfile.isWearableCloakPath("wayward_cloak"));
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
