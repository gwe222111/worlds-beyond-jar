package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class RaceHeritageRulesTest {
    private static final Set<String> RACES = Set.of(
        "human","elf","dwarf","orc","beastfolk","dragonborn","fairy",
        "undead","construct","sea_folk","winged","giant_descendant","shadowborn","demonborn");

    @Test
    void everyPlayableRaceHasOneDistinctPassiveHeritage() {
        assertEquals(14, RaceHeritageRules.allAbilities().size());
        assertEquals(RACES, RaceHeritageRules.allAbilities().keySet());
        assertEquals(14, Set.copyOf(RaceHeritageRules.allAbilities().values()).size());
        for (String race : RACES) assertNotNull(RaceHeritageRules.abilityFor(race));
        assertNull(RaceHeritageRules.abilityFor("unknown"));
    }

    @Test
    void everyEvolutionChoiceAddsOneOfThreeDistinctBranchGifts() {
        assertEquals(RaceHeritageRules.BranchGift.MIGHT, RaceHeritageRules.branchGiftFor(1));
        assertEquals(RaceHeritageRules.BranchGift.BULWARK, RaceHeritageRules.branchGiftFor(2));
        assertEquals(RaceHeritageRules.BranchGift.SWIFTNESS, RaceHeritageRules.branchGiftFor(3));
        assertNull(RaceHeritageRules.branchGiftFor(4));
    }

    @Test
    void repeatedBranchSelectionsIncreaseOnlyThatGiftUpToFourTiers() {
        assertEquals(-1, RaceHeritageRules.branchGiftAmplifier(0));
        assertEquals(0, RaceHeritageRules.branchGiftAmplifier(1));
        assertEquals(1, RaceHeritageRules.branchGiftAmplifier(2));
        assertEquals(2, RaceHeritageRules.branchGiftAmplifier(3));
        assertEquals(3, RaceHeritageRules.branchGiftAmplifier(4));
        assertEquals(3, RaceHeritageRules.branchGiftAmplifier(99));
    }

    @Test
    void racialAbilityPowerUsesOnlyTheFourApprovedEvolutionMilestones() {
        assertEquals(0, RaceHeritageRules.amplifierForPhases(0));
        assertEquals(0, RaceHeritageRules.amplifierForPhases(1));
        assertEquals(1, RaceHeritageRules.amplifierForPhases(2));
        assertEquals(1, RaceHeritageRules.amplifierForPhases(3));
        assertEquals(2, RaceHeritageRules.amplifierForPhases(4));
        assertEquals(2, RaceHeritageRules.amplifierForPhases(99));
        assertEquals(4, RaceHeritageRules.unlockedPhases(99));
    }
}
