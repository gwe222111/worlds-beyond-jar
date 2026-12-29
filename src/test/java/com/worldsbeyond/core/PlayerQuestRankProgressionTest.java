package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerQuestRankProgressionTest {
    @Test
    void rankLadderRunsFromEToWWithoutSsOrSss() {
        assertEquals(List.of("E", "D", "C", "B", "A", "S", "T", "U", "V", "W"),
            PlayerQuestProgress.rankNames());
        assertEquals(-1, PlayerQuestProgress.getRankIndex("SS"));
        assertEquals(-1, PlayerQuestProgress.getRankIndex("SSS"));
    }

    @Test
    void everyRankHasTheExpectedProgressBoundary() {
        assertEquals("E", PlayerQuestProgress.rankAtProgress(0));
        assertEquals("D", PlayerQuestProgress.rankAtProgress(100));
        assertEquals("C", PlayerQuestProgress.rankAtProgress(250));
        assertEquals("B", PlayerQuestProgress.rankAtProgress(450));
        assertEquals("A", PlayerQuestProgress.rankAtProgress(700));
        assertEquals("S", PlayerQuestProgress.rankAtProgress(1000));
        assertEquals("T", PlayerQuestProgress.rankAtProgress(1400));
        assertEquals("U", PlayerQuestProgress.rankAtProgress(1900));
        assertEquals("V", PlayerQuestProgress.rankAtProgress(2500));
        assertEquals("W", PlayerQuestProgress.rankAtProgress(3200));
        assertEquals("W", PlayerQuestProgress.rankAtProgress(Integer.MAX_VALUE));
    }

    @Test
    void rankThresholdLookupIsCaseInsensitiveAndRejectsRemovedTiers() {
        assertEquals(1000, PlayerQuestProgress.getRankThreshold("s"));
        assertEquals(3200, PlayerQuestProgress.getRankThreshold("W"));
        assertEquals(-1, PlayerQuestProgress.getRankThreshold("SS"));
    }
    @Test
    void rankRewardsSaturateInsteadOfOverflowing() {
        assertEquals(3200, PlayerQuestProgress.cappedProgress(3100, Integer.MAX_VALUE));
        assertEquals(3200, PlayerQuestProgress.cappedProgress(Integer.MAX_VALUE, 500));
        assertEquals(0, PlayerQuestProgress.cappedProgress(-100, 0));
    }

    @Test
    void ordinaryHostileMobsGrantSmallRankProgress() {
        assertEquals(1, PlayerQuestProgress.calculateMobKillReward(20.0F, 1, false));
        assertEquals(2, PlayerQuestProgress.calculateMobKillReward(40.0F, 1, false));
        assertEquals(2, PlayerQuestProgress.calculateMobKillReward(20.0F, 25, false));
        assertEquals(3, PlayerQuestProgress.calculateMobKillReward(40.0F, 25, false));
    }

    @Test
    void bossesAndEliteMobsKeepTheirLargerRewards() {
        assertEquals(26, PlayerQuestProgress.calculateMobKillReward(100.0F, 1, true));
        assertEquals(250, PlayerQuestProgress.calculateMobKillReward(100000.0F, 100, true));
    }

    @Test
    void moddedEnemiesAndBossesAreEligibleForProgressRewards() {
        assertTrue(PlayerQuestProgress.isRewardEligibleMob(true, false, 20.0F),
            "A modded hostile implementing Enemy should count even with low health");
        assertTrue(PlayerQuestProgress.isRewardEligibleMob(false, true, 20.0F),
            "Named bosses should count even when they do not implement Enemy");
        assertTrue(PlayerQuestProgress.isRewardEligibleMob(false, false, 80.0F),
            "Oversized elite creatures should count even without Enemy");
        assertFalse(PlayerQuestProgress.isRewardEligibleMob(false, false, 79.9F),
            "Ordinary passive creatures must not grant hostile-kill progress");
    }

}
