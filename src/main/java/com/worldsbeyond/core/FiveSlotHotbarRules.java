package com.worldsbeyond.core;

/**
 * Shared rules for the reduced quick-access bar.
 *
 * The vanilla player inventory container is retained for compatibility, but
 * only indices 0-4 are valid quick-access slots. Legacy indices 5-8 are
 * inactive and their contents are migrated into the backpack when possible.
 */
public final class FiveSlotHotbarRules {
    public static final int SLOT_COUNT = 5;

    private FiveSlotHotbarRules() {
    }

    public static int clampSelectedSlot(int selectedSlot) {
        return Math.max(0, Math.min(SLOT_COUNT - 1, selectedSlot));
    }

    /**
     * Mirrors vanilla mouse-wheel direction while wrapping inside the five
     * active slots. Positive scroll moves toward the previous slot.
     */
    public static int scrollSelectedSlot(int selectedSlot, double scrollDelta) {
        int current = clampSelectedSlot(selectedSlot);
        if (!Double.isFinite(scrollDelta) || scrollDelta == 0.0D) {
            return current;
        }

        int direction = scrollDelta > 0.0D ? -1 : 1;
        return Math.floorMod(current + direction, SLOT_COUNT);
    }

    public static boolean isActiveSlot(int selectedSlot) {
        return selectedSlot >= 0 && selectedSlot < SLOT_COUNT;
    }
}
