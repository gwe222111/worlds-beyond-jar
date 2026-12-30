package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CloakSleepRecoveryProfileTest {
    @Test
    void ordinaryBedRecoveryMatchesArmorRules() {
        assertEquals(100, CloakSleepRecoveryProfile.recoveryPercent(false, false, false));
        assertEquals(20, CloakSleepRecoveryProfile.recoveryPercent(false, true, false));
    }

    @Test
    void bedrollRecoveryMatchesArmorRules() {
        assertEquals(40, CloakSleepRecoveryProfile.recoveryPercent(true, false, false));
        assertEquals(10, CloakSleepRecoveryProfile.recoveryPercent(true, true, false));
    }

    @Test
    void weaversClothingAddsTwentyPercentagePoints() {
        assertEquals(120, CloakSleepRecoveryProfile.recoveryPercent(false, false, true));
        assertEquals(40, CloakSleepRecoveryProfile.recoveryPercent(false, true, true));
        assertEquals(60, CloakSleepRecoveryProfile.recoveryPercent(true, false, true));
        assertEquals(30, CloakSleepRecoveryProfile.recoveryPercent(true, true, true));
    }

    @Test
    void weaversParadiseTextileClothingPathsAreRecognized() {
        String[] clothing = {
            "shirt_cotton", "long_sleeve_cotton", "sweater_wool", "poncho",
            "cotton_crop_top_long_sleeved", "t_shirt", "tank_top", "wool_vest",
            "cotton_hoodie", "wool_hoodie", "pants_jeans", "pants_cotton",
            "overalls", "skirt_cotton", "pompon_hat", "cap", "ushanka",
            "leather_gloves", "choker", "thigh_highs_cotton",
            "hand_warmers_silk", "cotton_cape"
        };
        for (String path : clothing) {
            org.junit.jupiter.api.Assertions.assertTrue(
                CloakSleepRecoveryProfile.isWeaversClothingPath(path), path);
        }
        org.junit.jupiter.api.Assertions.assertFalse(
            CloakSleepRecoveryProfile.isWeaversClothingPath("bottled_dye"));
        org.junit.jupiter.api.Assertions.assertFalse(
            CloakSleepRecoveryProfile.isWeaversClothingPath("cotton_cloth"));
    }

    @Test
    void recoveryAboveOneHundredCreatesAStoredRestedBuffer() {
        CloakSleepRecoveryProfile.RecoveryResult result =
            CloakSleepRecoveryProfile.recover(100.0F, 120);
        assertEquals(0.0F, result.remainingTiredness(), 0.0001F);
        assertEquals(20.0F, result.restedBuffer(), 0.0001F);
    }

    @Test
    void normalRecoveryLeavesTheExpectedFractionOfFatigue() {
        CloakSleepRecoveryProfile.RecoveryResult result =
            CloakSleepRecoveryProfile.recover(100.0F, 40);
        assertEquals(60.0F, result.remainingTiredness(), 0.0001F);
        assertEquals(0.0F, result.restedBuffer(), 0.0001F);
    }
}
