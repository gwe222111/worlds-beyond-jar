package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DivineArtifactProgressionTest {
    @Test
    void relicIsNotAwardedBeforePathLevelFive() {
        assertEquals(0, DivineArtifactSystem.tierForLevel(1));
        assertEquals(0, DivineArtifactSystem.tierForLevel(4));
        assertEquals(1, DivineArtifactSystem.tierForLevel(5));
    }

    @Test
    void relicRanksAreDistributedAcrossTheFullThreeHundredSixtyFourLevelPath() {
        int[] levels = {1, 4, 5, 56, 57, 107, 108, 158, 159, 210, 211, 261, 262, 312, 313, 363, 364};
        int[] expectedTiers = {0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8};

        for (int i = 0; i < levels.length; i++) {
            assertEquals(expectedTiers[i], DivineArtifactSystem.tierForLevel(levels[i]),
                "Wrong relic tier at path level " + levels[i]);
        }
    }

    @Test
    void relicTierNeverExceedsEightAndReachesTrueFormAtPathCap() {
        assertEquals(1, DivineArtifactSystem.tierForLevel(40));
        assertEquals(7, DivineArtifactSystem.tierForLevel(363));
        assertEquals(8, DivineArtifactSystem.tierForLevel(364));
        assertEquals(8, DivineArtifactSystem.tierForLevel(Integer.MAX_VALUE));
    }

    @Test
    void relicPassiveResonanceGrowsAtThreeSixAndEightRanks() {
        int[] ranks = {0, 1, 2, 3, 4, 5, 6, 7, 8, 99};
        int[] bonuses = {0, 0, 0, 1, 1, 1, 2, 2, 3, 3};
        for (int i = 0; i < ranks.length; i++) {
            assertEquals(bonuses[i], DivineArtifactPowerCatalog.passiveRankBonusForTier(ranks[i]),
                "Unexpected passive awakening at relic rank " + ranks[i]);
        }
    }

    @Test
    void relicPassiveProcCooldownImprovesWithRankAndMasteryButKeepsSafetyFloor() {
        assertEquals(100, DivineArtifactPowerCatalog.scaledProcCooldownTicks(100, 1, 0));
        assertEquals(77, DivineArtifactPowerCatalog.scaledProcCooldownTicks(100, 8, 3));
        assertEquals(123, DivineArtifactPowerCatalog.scaledProcCooldownTicks(160, 8, 3));
        assertEquals(40, DivineArtifactPowerCatalog.scaledProcCooldownTicks(40, 8, 3));
        assertEquals(40, DivineArtifactPowerCatalog.scaledProcCooldownTicks(1, 8, 3));
        assertEquals(100, DivineArtifactPowerCatalog.scaledProcCooldownTicks(100, 0, 0));
    }

    @Test
    void everyArtifactTierHasAnExactLevelMilestoneAndNextMilestone() {
        int[] milestoneLevels = {5, 57, 108, 159, 211, 262, 313, 364};
        for (int tier = 1; tier <= milestoneLevels.length; tier++) {
            int level = milestoneLevels[tier - 1];
            assertEquals(level, DivineArtifactSystem.levelForTier(tier));
            assertEquals(tier, DivineArtifactSystem.tierForLevel(level));
            assertEquals(level, DivineArtifactSystem.nextTierLevel(tier - 1));
            if (level > 5) assertEquals(tier - 1, DivineArtifactSystem.tierForLevel(level - 1));
        }
        assertEquals(0, DivineArtifactSystem.nextTierLevel(8));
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
    void divinePathXpCurveScalesAppropriatelyToThe364LevelCap() {
        assertEquals(172, DivineProgress.pathXpRequiredForLevel(1));
        assertEquals(32384, DivineProgress.pathXpRequiredForLevel(129));
        assertEquals(152933, DivineProgress.pathXpRequiredForLevel(364));
    }

    @Test
    void divinePathAwardsExactlySevenHundredTwentyNinePointsByLevelThreeHundredSixtyFour() {
        assertEquals(364, DivineProgress.MAX_LEVEL);
        assertEquals(729, DivineProgress.MAX_UPGRADE_POINTS);
        assertEquals(1, DivineProgress.pointsEarnedAtLevel(1));
        assertEquals(79, DivineProgress.pointsEarnedAtLevel(40));
        assertEquals(257, DivineProgress.pointsEarnedAtLevel(129));
        assertEquals(729, DivineProgress.pointsEarnedAtLevel(364));
        assertEquals(729, DivineProgress.pointsEarnedAtLevel(999));

        int previous = 1;
        for (int level = 2; level <= DivineProgress.MAX_LEVEL; level++) {
            int current = DivineProgress.pointsEarnedAtLevel(level);
            int award = current - previous;
            assertTrue(award == 2 || award == 3,
                "Each level should award two or three points, level " + level);
            previous = current;
        }
    }

    @Test
    void divinePointRewardsSaturateInsteadOfOverflowing() {
        assertEquals(729, DivineProgress.cappedPointTotal(700, Integer.MAX_VALUE));
        assertEquals(729, DivineProgress.cappedPointTotal(Integer.MAX_VALUE, 100));
        assertEquals(0, DivineProgress.cappedPointTotal(-100, 0));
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
    void divineSkillTreeContains253NodesInTheRequestedCategories() {
        assertEquals(253, DivineSkillTree.nodes().size());
        assertEquals(3, DivineSkillTree.activeNodeCount());
        assertEquals(60, DivineSkillTree.passiveNodeCount());
        assertEquals(190, DivineSkillTree.attributeNodeCount());
        assertEquals(377, DivineSkillTree.totalNodeCost(),
            "Buying every node should consume 377 of the 729 available points");
        assertEquals(352, DivineProgress.MAX_UPGRADE_POINTS - DivineSkillTree.totalNodeCost(),
            "The capped build should leave 352 points for direct attribute training");

        Set<String> ids = new HashSet<>();
        for (DivineSkillTree.Node node : DivineSkillTree.nodes()) {
            assertTrue(ids.add(node.id()), "Duplicate skill node: " + node.id());
            assertEquals(node, DivineSkillTree.byId(node.id()),
                "Indexed node lookup must return the catalogue node: " + node.id());
            if (!node.prerequisite().isBlank()) {
                assertTrue(ids.contains(node.prerequisite())
                    || DivineSkillTree.nodes().stream().anyMatch(parent ->
                        parent.id().equals(node.prerequisite())),
                    "Missing prerequisite for " + node.id());
            }
        }
        assertNull(DivineSkillTree.byId("not_a_real_node"));
        assertNull(DivineSkillTree.byId(null));
        assertTrue(ids.containsAll(Set.of(
            "warrior_heart", "predator_instinct", "bastion_skin", "last_stand",
            "pathfinder_stride", "evasive_instinct", "arcane_efficiency", "spell_echo",
            "vital_surge", "sanctuary_pulse", "divine_bounty", "celestial_reserve",
            "patron_awakening", "divine_burst", "divine_ward",
            "combat_edge", "combat_flow", "divine_guard", "unyielding_soul",
            "swift_step", "wind_dancer", "arcane_resonance", "arcane_mastery", "vital_spark",
            "divine_resonance", "divine_mastery", "divine_transcendence", "divine_avatar",
            "attribute_strength_01", "attribute_adventure_23"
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
    @Test
    void everyDeityHasItsOwnNamedPassiveArtifactPower() {
        Set<String> passiveNames = new HashSet<>();
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            String passiveName = DivineArtifactPowerCatalog.passiveNameForDeityId(deity.id());
            assertNotNull(passiveName, "Missing passive artifact power for " + deity.id());
            assertTrue(passiveNames.add(passiveName), "Duplicate passive artifact power: " + passiveName);
        }
        assertEquals(65, passiveNames.size());
    }

    @Test
    void artifactPassiveStrengthensAtTheThirdSixthAndEighthRanks() {
        assertEquals(0, DivineArtifactPowerCatalog.passiveRankBonusForTier(1));
        assertEquals(0, DivineArtifactPowerCatalog.passiveRankBonusForTier(2));
        assertEquals(1, DivineArtifactPowerCatalog.passiveRankBonusForTier(3));
        assertEquals(1, DivineArtifactPowerCatalog.passiveRankBonusForTier(5));
        assertEquals(2, DivineArtifactPowerCatalog.passiveRankBonusForTier(6));
        assertEquals(2, DivineArtifactPowerCatalog.passiveRankBonusForTier(7));
        assertEquals(3, DivineArtifactPowerCatalog.passiveRankBonusForTier(8));
        assertEquals(3, DivineArtifactPowerCatalog.passiveRankBonusForTier(99));
    }

    @Test
    void everyDeityHasAnExplicitPassiveTriggerAndSeveralTriggerFamilies() {
        Set<DivineArtifactPowerCatalog.Trigger> triggers = new HashSet<>();
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            DivineArtifactPowerCatalog.Trigger trigger =
                DivineArtifactPowerCatalog.triggerForDeityId(deity.id());
            assertNotNull(trigger, "Missing passive trigger for " + deity.id());
            assertNotNull(DivineArtifactPowerCatalog.triggerDescription(deity.id()));
            triggers.add(trigger);
        }
        assertTrue(triggers.size() >= 15,
            "Relic passives should include at least ten distinct activation styles");
    }

    @Test
    void bossAndArtisanRelicsHaveDedicatedPassiveTriggers() {
        assertEquals(DivineArtifactPowerCatalog.Trigger.ON_BOSS_HIT,
            DivineArtifactPowerCatalog.triggerForDeityId("marduk"));
        assertEquals(DivineArtifactPowerCatalog.Trigger.ON_BLOCK_BREAK,
            DivineArtifactPowerCatalog.triggerForDeityId("hephaestus"));
        assertEquals(DivineArtifactPowerCatalog.Trigger.ON_BLOCK_BREAK,
            DivineArtifactPowerCatalog.triggerForDeityId("svarog"));
        assertEquals(DivineArtifactPowerCatalog.Trigger.RAIN,
            DivineArtifactPowerCatalog.triggerForDeityId("tlaloc"));
        assertEquals(DivineArtifactPowerCatalog.Trigger.FULL_HEALTH,
            DivineArtifactPowerCatalog.triggerForDeityId("baldr"));
    }


    @Test
    void divinePathHasNineStagesAlignedWithAllEightRelicAwakenings() {
        int[] levels = {1, 4, 5, 56, 57, 107, 108, 158, 159, 210, 211, 261, 262, 312, 313, 363, 364};
        int[] expected = {0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8};
        for (int i = 0; i < levels.length; i++) {
            assertEquals(expected[i], DivineProgress.pathStageIndex(levels[i]),
                "Wrong path stage at level " + levels[i]);
        }
        int[] milestones = {5, 57, 108, 159, 211, 262, 313, 364};
        for (int i = 0; i < milestones.length; i++) {
            assertEquals(milestones[i], DivineProgress.nextPathStageLevel(milestones[i] - 1));
            assertEquals(i + 1, DivineProgress.pathStageIndex(milestones[i]));
        }
        assertEquals(0, DivineProgress.nextPathStageLevel(364));
        assertEquals("Божественное совершенство", DivineProgress.pathStage(364).name());
    }

    @Test
    void chosenPatronFocusScalesWithPathStagesAndRemainsSpecialized() {
        assertEquals(1.0F, DivineProgress.patronPhysicalDamageMultiplier(
            DivineCatalog.Focus.COMBAT, 1), 0.0001F);
        assertEquals(1.048F, DivineProgress.patronPhysicalDamageMultiplier(
            DivineCatalog.Focus.COMBAT, 364), 0.0001F);
        assertEquals(1.024F, DivineProgress.patronPhysicalDamageMultiplier(
            DivineCatalog.Focus.BALANCED, 364), 0.0001F);

        assertEquals(1.06F, DivineProgress.patronSpellDamageMultiplier(
            DivineCatalog.Focus.MAGIC, 364), 0.0001F);
        assertEquals(0.956F, DivineProgress.patronDamageTakenMultiplier(
            DivineCatalog.Focus.DEFENSE, 364), 0.0001F);
        assertEquals(0.036D, DivineProgress.patronMovementSpeedBonus(
            DivineCatalog.Focus.EXPLORATION, 364), 0.0001D);
        assertEquals(0.48F, DivineProgress.patronPeriodicHealingBonus(
            DivineCatalog.Focus.RECOVERY, 364), 0.0001F);

        assertEquals(1.072F, DivineProgress.patronAbilityPowerMultiplier(
            DivineCatalog.Focus.ELEMENTAL, 364), 0.0001F);
        assertEquals(120, DivineProgress.patronAbilityDurationBonus(
            DivineCatalog.Focus.ELEMENTAL, 364));
        assertEquals(1.12D, DivineProgress.patronAbilityRadiusBonus(
            DivineCatalog.Focus.ELEMENTAL, 364), 0.0001D);
    }

    @Test
    void adventureAttributeUnlocksThreeLuckBreakpoints() {
        assertEquals(-1, DivineProgress.adventureLuckAmplifier(0));
        assertEquals(-1, DivineProgress.adventureLuckAmplifier(24));
        assertEquals(0, DivineProgress.adventureLuckAmplifier(25));
        assertEquals(1, DivineProgress.adventureLuckAmplifier(60));
        assertEquals(2, DivineProgress.adventureLuckAmplifier(90));
        assertEquals(2, DivineProgress.adventureLuckAmplifier(999));
    }

    @Test
    void passiveBranchesUnlockMasterySealsAtThreeSixAndNineRanks() {
        assertEquals(0, DivineSkillTree.masteryTierForRanks(0));
        assertEquals(0, DivineSkillTree.masteryTierForRanks(2));
        assertEquals(1, DivineSkillTree.masteryTierForRanks(3));
        assertEquals(1, DivineSkillTree.masteryTierForRanks(5));
        assertEquals(2, DivineSkillTree.masteryTierForRanks(6));
        assertEquals(2, DivineSkillTree.masteryTierForRanks(8));
        assertEquals(3, DivineSkillTree.masteryTierForRanks(9));
        assertEquals(3, DivineSkillTree.masteryTierForRanks(99));

        for (DivineSkillTree.Branch branch : DivineSkillTree.Branch.values()) {
            assertEquals(3, DivineSkillTree.masteryTierCount(branch),
                "Every branch should be able to unlock all three mastery seals: " + branch);
        }
    }

    @Test
    void signatureAbilityUpgradesContinueThroughTheFullDivinePath() {
        int[][] milestones = {
            {4, 10}, {36, 2}, {108, 3}, {211, 4}, {313, 6}, {364, 5}
        };
        String[] ids = {
            "patron_awakening", "divine_resonance", "divine_mastery",
            "divine_transcendence", "divine_avatar", "celestial_reserve"
        };
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            DivineSkillTree.Node node = DivineSkillTree.nodes().stream()
                .filter(candidate -> candidate.id().equals(id))
                .findFirst().orElseThrow();
            assertEquals(milestones[i][0], node.requiredLevel(),
                "Wrong late-game ability milestone for " + id);
            assertEquals(milestones[i][1], node.cost(),
                "Wrong point cost for " + id);
        }
        assertEquals(129, DivineSkillTree.nodes().stream()
            .filter(node -> node.id().equals("divine_burst")).findFirst().orElseThrow().requiredLevel());
        assertEquals(262, DivineSkillTree.nodes().stream()
            .filter(node -> node.id().equals("divine_ward")).findFirst().orElseThrow().requiredLevel());
    }

    @Test
    void everyDeityHasAnExplicitRoleBalancedActiveAbilityCooldown() {
        assertEquals(65, DivineCatalog.all().size());
        assertEquals(65, DivineAbilityCooldowns.profileCount());
        Set<Integer> cooldowns = new HashSet<>();
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            assertTrue(DivineAbilityCooldowns.hasProfile(deity.id()),
                "Missing active ability cooldown for " + deity.id());
            int ticks = DivineAbilityCooldowns.ticksFor(deity.id());
            assertTrue(ticks >= 900 && ticks <= 1500,
                "Unbalanced base cooldown for " + deity.id());
            assertTrue(ticks != 1200,
                "Every patron should have an explicit role-based cooldown: " + deity.id());
            cooldowns.add(ticks);
        }
        assertEquals(4, cooldowns.size(),
            "Ability cooldowns should reflect four distinct gameplay roles");
    }

    @Test
    void patronAbilityCooldownScalingKeepsRoleDifferencesAtEndgame() {
        int quickBase = DivineAbilityCooldowns.scaledCooldownTicks(900, 1, 0, 0, false, 0);
        int supportBase = DivineAbilityCooldowns.scaledCooldownTicks(1500, 1, 0, 0, false, 0);
        assertEquals(862, quickBase);
        assertEquals(1436, supportBase);
        assertTrue(supportBase > quickBase,
            "Support abilities must retain a longer recovery time than mobility abilities");

        int quickAtEndgame = DivineAbilityCooldowns.scaledCooldownTicks(900, 8, 12, 99, true, 11);
        int supportAtEndgame = DivineAbilityCooldowns.scaledCooldownTicks(1500, 8, 12, 99, true, 11);
        assertEquals(378, quickAtEndgame);
        assertEquals(628, supportAtEndgame);
        assertTrue(supportAtEndgame > quickAtEndgame,
            "Endgame mastery must not flatten all patron cooldowns into one value");
        assertTrue(quickAtEndgame < quickBase,
            "Artifact rank, mastery, Energy and Divine passives must reduce recovery time");
        assertTrue(DivineAbilityCooldowns.scaledCooldownTicks(900, 99, 99, 99, true, 99) >= 300,
            "Ability cooldown must preserve the five-second safety floor");
    }

    @Test
    void eachPatronFocusResonatesWithItsMatchingDivinePathBranch() {
        assertEquals(DivineSkillTree.Branch.COMBAT,
            DivineSkillTree.branchForFocus(DivineCatalog.Focus.COMBAT));
        assertEquals(DivineSkillTree.Branch.DEFENSE,
            DivineSkillTree.branchForFocus(DivineCatalog.Focus.DEFENSE));
        assertEquals(DivineSkillTree.Branch.MOBILITY,
            DivineSkillTree.branchForFocus(DivineCatalog.Focus.EXPLORATION));
        assertEquals(DivineSkillTree.Branch.MAGIC,
            DivineSkillTree.branchForFocus(DivineCatalog.Focus.MAGIC));
        assertEquals(DivineSkillTree.Branch.MAGIC,
            DivineSkillTree.branchForFocus(DivineCatalog.Focus.ELEMENTAL));
        assertEquals(DivineSkillTree.Branch.RECOVERY,
            DivineSkillTree.branchForFocus(DivineCatalog.Focus.RECOVERY));
        assertEquals(DivineSkillTree.Branch.DIVINE,
            DivineSkillTree.branchForFocus(DivineCatalog.Focus.BALANCED));
        assertEquals(0, DivineSkillTree.masteryTierForRanks(2));
        assertEquals(1, DivineSkillTree.masteryTierForRanks(3));
        assertEquals(2, DivineSkillTree.masteryTierForRanks(6));
        assertEquals(3, DivineSkillTree.masteryTierForRanks(9));
    }

}
