package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DivineArtifactProgressionTest {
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
    void memoryImprovesTrainingXpUpToEighteenPercent() {
        assertEquals(10, DivineProgress.withMemoryTrainingBonus(10, 0));
        assertEquals(11, DivineProgress.withMemoryTrainingBonus(10, 50));
        assertEquals(12, DivineProgress.withMemoryTrainingBonus(10, 99));
        assertEquals(118, DivineProgress.withMemoryTrainingBonus(100, 99));
    }

    @Test
    void charismaBoostsLargeFavorRewardsButNotRoutineKillFavor() {
        assertEquals(1, DivineProgress.withCharismaFavorBonus(1, 99));
        assertEquals(100, DivineProgress.withCharismaFavorBonus(100, 0));
        assertEquals(115, DivineProgress.withCharismaFavorBonus(100, 99));
    }

    @Test
    void energyReducesLongAbilityCooldownsButNeverBelowFiveSeconds() {
        assertEquals(1000, DivineProgress.applyEnergyCooldownReduction(1000, 0));
        assertEquals(820, DivineProgress.applyEnergyCooldownReduction(1000, 99));
        assertEquals(300, DivineProgress.applyEnergyCooldownReduction(300, 99));
    }

    @Test
    void strengthAndAgilityImproveEpicFightDamageWithHardCaps() {
        assertEquals(1.0F, DivineProgress.strengthDamageMultiplier(0), 0.0001F);
        assertEquals(1.1188F, DivineProgress.strengthDamageMultiplier(99), 0.0001F);
        assertEquals(1.0F, DivineProgress.agilityDamageMultiplier(0), 0.0001F);
        assertEquals(1.0594F, DivineProgress.agilityDamageMultiplier(99), 0.0001F);
        assertEquals(1.1188F, DivineProgress.strengthDamageMultiplier(999), 0.0001F);
    }

    @Test
    void physiqueReducesIncomingDamageAndIntelligenceBoostsSpellDamage() {
        assertEquals(1.0F, DivineProgress.physiqueDamageTakenMultiplier(0), 0.0001F);
        assertEquals(0.8812F, DivineProgress.physiqueDamageTakenMultiplier(99), 0.0001F);
        assertEquals(1.0F, DivineProgress.intelligenceSpellDamageMultiplier(0), 0.0001F);
        assertEquals(1.198F, DivineProgress.intelligenceSpellDamageMultiplier(99), 0.0001F);
    }

    @Test
    void energyReducesIronSpellManaCostWithoutMakingSpellsFree() {
        assertEquals(100, DivineProgress.applyEnergyManaCostReduction(100, 0));
        assertEquals(85, DivineProgress.applyEnergyManaCostReduction(100, 99));
        assertEquals(9, DivineProgress.applyEnergyManaCostReduction(10, 99));
        assertEquals(1, DivineProgress.applyEnergyManaCostReduction(1, 99));
        assertEquals(0, DivineProgress.applyEnergyManaCostReduction(0, 99));
    }

    @Test
    void divinePathAwardsExactlyTwoHundredFiftyPointsByLevelOneHundredTwentyNine() {
        assertEquals(1, DivineProgress.pointsEarnedAtLevel(1));
        assertEquals(77, DivineProgress.pointsEarnedAtLevel(40));
        assertEquals(250, DivineProgress.pointsEarnedAtLevel(129));
        assertEquals(250, DivineProgress.pointsEarnedAtLevel(999));

        int previous = 1;
        for (int level = 2; level <= DivineProgress.MAX_LEVEL; level++) {
            int current = DivineProgress.pointsEarnedAtLevel(level);
            int award = current - previous;
            assertTrue(award == 1 || award == 2,
                "Each level should award one or two points, level " + level);
            previous = current;
        }
    }

    @Test
    void passiveManaEfficiencyStacksAfterEnergyButNeverMakesSpellsFree() {
        assertEquals(100, DivineProgress.applyArcaneEfficiencyDiscount(100, false));
        assertEquals(95, DivineProgress.applyArcaneEfficiencyDiscount(100, true));
        assertEquals(1, DivineProgress.applyArcaneEfficiencyDiscount(1, true));
        assertEquals(0, DivineProgress.applyArcaneEfficiencyDiscount(0, true));
    }

    @Test
    void celestialReserveShortensCooldownButKeepsFiveSecondMinimum() {
        assertEquals(1000, DivineProgress.applyCelestialCooldownReduction(1000, false));
        assertEquals(950, DivineProgress.applyCelestialCooldownReduction(1000, true));
        assertEquals(300, DivineProgress.applyCelestialCooldownReduction(300, true));
    }

    @Test
    void divineBountyOnlyImprovesMeaningfulFavorRewards() {
        assertEquals(1, DivineProgress.withDivineBountyBonus(1, true));
        assertEquals(100, DivineProgress.withDivineBountyBonus(100, false));
        assertEquals(110, DivineProgress.withDivineBountyBonus(100, true));
    }

    @Test
    void divineSkillTreeContainsTwentySixUniqueNodesIncludingTwelvePassives() {
        assertEquals(26, DivineSkillTree.nodes().size());
        Set<String> ids = new HashSet<>();
        for (DivineSkillTree.Node node : DivineSkillTree.nodes()) {
            assertTrue(ids.add(node.id()), "Duplicate skill node: " + node.id());
        }
        assertTrue(ids.containsAll(Set.of(
            "warrior_heart", "predator_instinct", "bastion_skin", "last_stand",
            "pathfinder_stride", "evasive_instinct", "arcane_efficiency", "spell_echo",
            "vital_surge", "sanctuary_pulse", "divine_bounty", "celestial_reserve"
        )));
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
