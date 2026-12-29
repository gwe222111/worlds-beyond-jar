package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakCombatProfileTest {
    @Test
    void allTwentyEightRegisteredCloaksHaveDistinctCombatProfiles() {
        String[] paths = {
            "cloak", "mirage_cloak", "wayward_cloak", "dark_cloak",
            "inkblot_cloak", "eclipse_cloak", "raven_cloak", "ronin_cloak",
            "spider_cloak", "viper_cloak", "runic_cloak", "desert_wanderer_cloak",
            "horizon_cloak", "royal_cloak", "crimson_cloak",
            "commander_cloak", "burgundy_commander_cloak", "knight_cloak",
            "silver_knight_cloak", "cowboy_cloak", "wizard_cloak", "elven_cloak",
            "ascetic_cloak", "shellguard_cloak", "zenith_cloak", "mentor_cloak",
            "traveler_cloak",
            "umbral_coat"
        };

        Set<CloakCombatProfile.Stats> profiles = new HashSet<>();
        for (String path : paths) {
            CloakCombatProfile.Stats stats = CloakCombatProfile.forRegistryPath(path);
            assertNotNull(stats, path);
            assertTrue(stats.attackDamage() > 0.0D, path);
            assertTrue(stats.armor() > 0.0D, path);
            profiles.add(stats);
        }
        assertEquals(28, profiles.size());
    }

    @Test
    void umbralCoatHasItsOwnEndgameCombatProfile() {
        assertEquals(new CloakCombatProfile.Stats(0.75D, 0.85D, 0.10D),
            CloakCombatProfile.forRegistryPath("umbral_coat"));
    }

    @Test
    void compoundNamesAndGlidingVariantsKeepTheirBaseProfile() {
        assertTrue(CloakCombatProfile.forRegistryPath("crimson_kings_cloak").attackDamage()
            > CloakCombatProfile.forRegistryPath("kings_cloak").attackDamage());
        assertEquals(CloakCombatProfile.forRegistryPath("shadow_cloak"),
            CloakCombatProfile.forRegistryPath("gliding_shadow_cloak"));
        assertEquals(CloakCombatProfile.forRegistryPath("desert_wanderer_cloak"),
            CloakCombatProfile.forRegistryPath("gliding_desert_wanderer_cloak"));
    }

    @Test
    void unknownCloaksReceiveOnlyAModestFallbackAndNonCloaksAreIgnored() {
        assertEquals(new CloakCombatProfile.Stats(0.15D, 0.40D, 0.0D),
            CloakCombatProfile.forRegistryPath("unknown_cloak"));
        assertNull(CloakCombatProfile.forRegistryPath("kings_crown"));
        assertNull(CloakCombatProfile.forRegistryPath("wizard_hat"));
    }

    @Test
    void fiveStarIchorLiningImprovesTheCloaksBaseCombatStats() {
        CloakCombatProfile.Stats base = CloakCombatProfile.forRegistryPath("viper_cloak");
        CloakCombatProfile.Stats improved = CloakLiningData.withLining(
            base, CloakLiningItem.Tier.ICHOR.ordinal(), 1.0F);

        assertEquals(1.76D, improved.attackDamage(), 0.0001D);
        assertEquals(1.16D, improved.armor(), 0.0001D);
        assertEquals(0.28D, improved.armorToughness(), 0.0001D);
    }
}
