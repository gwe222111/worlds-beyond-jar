package com.worldsbeyond.core;

import java.util.Locale;
import java.util.Set;

/**
 * Pure balance rules for the optional Sleep Rework integration.
 * Sleep Rework expresses tiredness as a fraction of its configured sleep threshold
 * (1.0 by default), so the reserve is kept in the same units.
 */
public final class SleepRecoveryRules {
    public static final float DEFAULT_SLEEP_THRESHOLD = 1.0F;
    public static final float ARMOR_RECOVERY = 0.20F;
    public static final float CLOTHING_RECOVERY_BONUS = 0.20F;
    public static final float MAX_RESERVE_FRACTION = 0.20F;

    private static final Set<String> CLOTHING_SLOTS = Set.of(
        "upperwear", "pants", "legwear", "gloves", "cape", "head"
    );
    private static final Set<String> CLOTHING_TOKENS = Set.of(
        "shirt", "sleeve", "hoodie", "sweater", "poncho", "top", "vest",
        "pants", "shorts", "skirt", "overalls", "highs", "warmers",
        "cape", "ushanka", "gloves", "hat"
    );

    private SleepRecoveryRules() {}

    public record Recovery(float remainingTiredness, float reserve) {}
    public record ReserveStep(float tiredness, float remainingReserve) {}

    /**
     * Armor limits rest to 20% recovery. A wearable Weavers Paradise clothing
     * item adds 20 percentage points. Clothing without armor can therefore
     * produce at most a reserve equal to 20% of the sleep threshold.
     */
    public static Recovery afterSleep(float tiredness, boolean wearingArmor,
                                      boolean wearingWeaversClothing, float minimumSleepLevel) {
        float starting = finiteNonNegative(tiredness);
        float recovery = wearingArmor ? ARMOR_RECOVERY : 1.0F;
        if (wearingWeaversClothing) recovery += CLOTHING_RECOVERY_BONUS;

        float remaining = starting * (1.0F - recovery);
        float reserveCapacity = reserveCapacity(minimumSleepLevel);
        if (remaining < 0.0F) {
            return new Recovery(0.0F, Math.min(reserveCapacity, -remaining));
        }
        return new Recovery(remaining, 0.0F);
    }

    /** Default-threshold convenience overload for simple callers and tests. */
    public static Recovery afterSleep(float tiredness, boolean wearingArmor,
                                      boolean wearingWeaversClothing) {
        return afterSleep(tiredness, wearingArmor, wearingWeaversClothing,
            DEFAULT_SLEEP_THRESHOLD);
    }

    /** Converts the requested 20% buffer into the configured tiredness scale. */
    public static float reserveCapacity(float minimumSleepLevel) {
        float threshold = finitePositive(minimumSleepLevel);
        if (threshold <= 0.0F) threshold = DEFAULT_SLEEP_THRESHOLD;
        return threshold * MAX_RESERVE_FRACTION;
    }

    public static float clampReserve(float reserve, float minimumSleepLevel) {
        return Math.min(reserveCapacity(minimumSleepLevel), finiteNonNegative(reserve));
    }

    /**
     * Applies incoming tiredness to the reserve first. Only the amount left
     * after the reserve is exhausted becomes normal Sleep Rework tiredness.
     */
    public static ReserveStep consumeReserve(float currentTiredness, float reserve) {
        float tiredness = finiteNonNegative(currentTiredness);
        float remaining = finiteNonNegative(reserve);
        float consumed = Math.min(tiredness, remaining);
        return new ReserveStep(tiredness - consumed, remaining - consumed);
    }

    public static boolean isWeaversClothingSlot(String slotId) {
        if (slotId == null) return false;
        return CLOTHING_SLOTS.contains(slotId.toLowerCase(Locale.ROOT));
    }

    /** Recognizes actual clothing IDs, not raw cloth, thread, dye or crafting parts. */
    public static boolean isWeaversClothing(String namespace, String path) {
        if (!"weaversparadise".equals(namespace) || path == null || path.isBlank()) return false;
        String normalized = path.toLowerCase(Locale.ROOT);
        if ("cap".equals(normalized)) return true;
        for (String token : normalized.split("[^a-z0-9]+")) {
            if (CLOTHING_TOKENS.contains(token)) return true;
        }
        return false;
    }

    private static float finiteNonNegative(float value) {
        return Float.isFinite(value) ? Math.max(0.0F, value) : 0.0F;
    }

    private static float finitePositive(float value) {
        return Float.isFinite(value) && value > 0.0F ? value : 0.0F;
    }
}
