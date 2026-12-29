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
    void allTwentySevenCloaksHaveDistinctCombatProfiles() {
        String[] paths = {
            "shadow_cloak", "mirage_cloak", "wayward_cloak", "dread_cloak",
            "inkblot_cloak", "eclipse_cloak", "raven_cloak", "ronin_cloak",
            "spider_cloak", "viper_cloak", "runic_cloak", "desert_wanderer_cloak",
            "horizon_cloak", "kings_cloak", "crimson_kings_cloak",
            "commanders_cloak", "burgundy_commanders_cloak", "knights_mantle",
            "silver_knights_mantle", "cowboy_cloak", "wizards_cloak", "elven_cloak",
            "ascetics_cloak", "shellguard_cloak", "zenith_cloak", "mentors_cloak",
            "travelers_cloak"
        };

        Set<CloakCombatProfile.Stats> profiles = new HashSet<>();
        for (String path : paths) {
            CloakCombatProfile.Stats stats = CloakCombatProfile.forRegistryPath(path);
            assertNotNull(stats, path);
            assertTrue(stats.attackDamage() > 0.0D, path);
            assertTrue(stats.armor() > 0.0D, path);
            profiles.add(stats);
        }
        assertEquals(27, profiles.size());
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
