package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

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
        CloakThermalProfile.Resistance resistance =
            CloakThermalProfile.forRegistryPath("frost_cloak");
        assertEquals(0.22D, resistance.cold(), 0.0001D);
        assertEquals(0.05D, resistance.heat(), 0.0001D);
    }

    @Test
    void hotThemedCloaksFavorHeatProtection() {
        CloakThermalProfile.Resistance resistance =
            CloakThermalProfile.forRegistryPath("desert_wanderer_cloak");
        assertEquals(0.05D, resistance.cold(), 0.0001D);
        assertEquals(0.22D, resistance.heat(), 0.0001D);
    }

    @Test
    void mirageCloakHasItsOwnBalancedProfile() {
        CloakThermalProfile.Resistance resistance =
            CloakThermalProfile.forRegistryPath("mirage_cloak");
        assertEquals(0.14D, resistance.cold(), 0.0001D);
        assertEquals(0.14D, resistance.heat(), 0.0001D);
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
    void glidingCloaksAndNonCloakItemsStayOutOfCuriosThermalProfiles() {
        assertNull(CloakThermalProfile.forRegistryPath("gliding_shadow_cloak"));
        assertNull(CloakThermalProfile.forRegistryPath("glider_traveler_cloak"));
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
