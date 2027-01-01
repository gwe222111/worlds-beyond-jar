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
    void repeatedBranchSelectionsGiveSmallCumulativeAttributeBonuses() {
        assertEquals(0.0D, RaceHeritageRules.branchGiftBonus(
            RaceHeritageRules.BranchGift.MIGHT, 0), 0.0001D);
        assertEquals(0.25D, RaceHeritageRules.branchGiftBonus(
            RaceHeritageRules.BranchGift.MIGHT, 1), 0.0001D);
        assertEquals(0.50D, RaceHeritageRules.branchGiftBonus(
            RaceHeritageRules.BranchGift.MIGHT, 2), 0.0001D);
        assertEquals(1.0D, RaceHeritageRules.branchGiftBonus(
            RaceHeritageRules.BranchGift.MIGHT, 4), 0.0001D);
        assertEquals(1.60D, RaceHeritageRules.branchGiftBonus(
            RaceHeritageRules.BranchGift.BULWARK, 4), 0.0001D);
        assertEquals(0.01D, RaceHeritageRules.branchGiftBonus(
            RaceHeritageRules.BranchGift.SWIFTNESS, 4), 0.0001D);
        assertEquals(0.01D, RaceHeritageRules.branchGiftBonus(
            RaceHeritageRules.BranchGift.SWIFTNESS, 99), 0.0001D);
    }

    @Test
    void stableBranchModifiersAreNotReplacedEveryUpdate() {
        assertFalse(RaceHeritageRules.branchGiftNeedsUpdate(false, 0.0D, 0.0D));
        assertTrue(RaceHeritageRules.branchGiftNeedsUpdate(false, 0.0D, 0.25D));
        assertFalse(RaceHeritageRules.branchGiftNeedsUpdate(true, 0.25D, 0.25D));
        assertFalse(RaceHeritageRules.branchGiftNeedsUpdate(true, 0.2500000001D, 0.25D));
        assertTrue(RaceHeritageRules.branchGiftNeedsUpdate(true, 0.25D, 0.50D));
        assertTrue(RaceHeritageRules.branchGiftNeedsUpdate(true, 0.25D, 0.0D));
        assertTrue(RaceHeritageRules.branchGiftNeedsUpdate(true, 0.25D, -1.0D));
        assertTrue(RaceHeritageRules.branchGiftNeedsUpdate(true, Double.NaN, 0.25D));
        assertFalse(RaceHeritageRules.branchGiftNeedsUpdate(false, 0.0D, Double.NaN));
    }


    @Test
    void branchGiftsRequireAValidConnectedEvolutionPath() {
        assertArrayEquals(new int[]{0, 2, 1, 1},
            RaceHeritageRules.countBranchSelections(
                new String[]{"1", "12", "121", "1213"}, 4));
        assertArrayEquals(new int[]{0, 1, 1, 0},
            RaceHeritageRules.countBranchSelections(
                new String[]{"2", "21", "999", "2131"}, 4));
        assertArrayEquals(new int[]{0, 1, 1, 1},
            RaceHeritageRules.countBranchSelections(
                new String[]{"1", "13", "132", "132"}, 4));
        assertArrayEquals(new int[]{0, 2, 1, 1},
            RaceHeritageRules.countBranchSelections(
                new String[]{"1", "13", "132", "1321"}, 99));
        assertArrayEquals(new int[4],
            RaceHeritageRules.countBranchSelections(null, 4));
    }


    @Test
    void patronGatedDivineBranchesPreserveLaterOrdinaryBranchGifts() {
        assertArrayEquals(new int[]{0, 1, 1, 1},
            RaceHeritageRules.countBranchSelections(
                new String[]{"4", "41", "412", "4123"}, 4));
        assertArrayEquals(new int[]{0, 1, 1, 1},
            RaceHeritageRules.countBranchSelections(
                new String[]{"2", "24", "243", "2431"}, 4));
        assertArrayEquals(new int[]{0, 0, 0, 0},
            RaceHeritageRules.countBranchSelections(
                new String[]{"4", "45", "453", "4531"}, 4));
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
