package com.worldsbeyond.core;

/** Pure recovery rules for ordinary beds and portable cloak bedrolls. */
public final class CloakSleepRecoveryProfile {
    private CloakSleepRecoveryProfile() {}

    /**
     * Textile clothing contributes twenty percentage points to any sleep result.
     * The additional recovery above 100% becomes a buffer that absorbs future fatigue.
     */
    public static int recoveryPercent(boolean bedroll, boolean wearingArmor, boolean wearingTextileClothing) {
        int base;
        if (bedroll) {
            base = wearingArmor ? 10 : 40;
        } else {
            base = wearingArmor ? 20 : 100;
        }
        return base + (wearingTextileClothing ? 20 : 0);
    }

    public static boolean isWeaversClothingPath(String path) {
        if (path == null) return false;
        String id = path.toLowerCase(java.util.Locale.ROOT);
        String[] clothingTokens = {
            "shirt", "sleeve", "crop_top", "top", "poncho", "sweater", "hoodie",
            "overall", "vest", "ushanka", "pompon_hat", "cap", "thigh",
            "hand_warmer", "pants", "shorts", "skirt", "cape", "glove", "choker"
        };
        for (String token : clothingTokens) {
            if (id.contains(token)) return true;
        }
        return false;
    }

    public static RecoveryResult recover(float currentTiredness, int recoveryPercent) {
        float fatigue = Float.isFinite(currentTiredness) ? Math.max(0.0F, currentTiredness) : 0.0F;
        int recovery = Math.max(0, Math.min(500, recoveryPercent));
        if (recovery <= 100) {
            float remaining = fatigue * (100 - recovery) / 100.0F;
            return new RecoveryResult(remaining, 0.0F);
        }

        float restedBuffer = fatigue * (recovery - 100) / 100.0F;
        return new RecoveryResult(0.0F, restedBuffer);
    }

    public record RecoveryResult(float remainingTiredness, float restedBuffer) {}
}
