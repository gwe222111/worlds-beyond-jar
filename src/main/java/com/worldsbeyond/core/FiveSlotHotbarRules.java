package com.worldsbeyond.core;

/**
 * Shared rules for the reduced quick-access bar.
 *
 * The vanilla player inventory remains 36 slots for save and mod compatibility,
 * but only indices 0-4 are valid quick-access slots. Indices 5-8 are removed
 * from the user interface and their contents are migrated into the backpack.
 */
public final class FiveSlotHotbarRules {
    public static final int SLOT_COUNT = 5;
    public static final int VANILLA_HOTBAR_SIZE = 9;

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

    /**
     * Identifies the four legacy hotbar indices that no longer have a UI slot.
     * Main inventory indices (9-35) are intentionally not affected.
     */
    public static boolean isRemovedHotbarSlot(int inventorySlot) {
        return inventorySlot >= SLOT_COUNT && inventorySlot < VANILLA_HOTBAR_SIZE;
    }
}
