package com.worldsbeyond.core;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DivineArtifactProgressionTest {
    @BeforeAll
    static void bootstrapMinecraftRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void relicIsNotAwardedBeforePathLevelFive() {
        assertEquals(0, DivineArtifactSystem.tierForLevel(1));
        assertEquals(0, DivineArtifactSystem.tierForLevel(4));
        assertEquals(1, DivineArtifactSystem.tierForLevel(5));
    }

    @Test
    void relicAdvancesAtEveryFiveLevelMilestone() {
        int[] levels = {5, 9, 10, 14, 15, 19, 20, 24, 25, 29, 30, 34, 35, 39, 40};
        int[] expectedTiers = {1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8};

        for (int i = 0; i < levels.length; i++) {
            assertEquals(expectedTiers[i], DivineArtifactSystem.tierForLevel(levels[i]),
                "Wrong relic tier at path level " + levels[i]);
        }
    }

    @Test
    void relicTierNeverExceedsEight() {
        assertEquals(8, DivineArtifactSystem.tierForLevel(40));
        assertEquals(8, DivineArtifactSystem.tierForLevel(99));
        assertEquals(8, DivineArtifactSystem.tierForLevel(Integer.MAX_VALUE));
    }

    @Test
    void everyCanonicalDeityHasOneDistinctArtifact() {
        assertEquals(65, DivineCatalog.all().size());
        assertEquals(65, DivineArtifactCatalog.all().size());

        Set<String> names = new HashSet<>();
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            DivineArtifactCatalog.Artifact artifact =
                DivineArtifactCatalog.byDeityId(deity.id());
            assertNotNull(artifact, "Missing artifact for " + deity.id());
            assertTrue(names.add(artifact.name()), "Duplicate artifact name: " + artifact.name());
        }
    }
}
