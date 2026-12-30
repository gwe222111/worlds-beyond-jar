package com.worldsbeyond.core;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A menu slot wrapper for one of the four removed quick-access cells.
 *
 * The original inventory reference, container index and coordinates are kept
 * intact so menu synchronization remains stable. Both sides use this wrapper
 * to stop direct clicks and quick-move operations from using indices 5-8.
 */
public final class DisabledHotbarSlot extends Slot {
    private DisabledHotbarSlot(Slot original) {
        super(original.container, original.getSlotIndex(), original.x, original.y);
    }

    /**
     * Replaces removed player-hotbar slots in-place without changing menu slot
     * count or ordering. Safe to call repeatedly as menus are opened/refreshed.
     */
    public static void hideInMenu(AbstractContainerMenu menu, Inventory inventory) {
        if (menu == null || inventory == null) {
            return;
        }

        for (int menuIndex = 0; menuIndex < menu.slots.size(); menuIndex++) {
            Slot original = menu.slots.get(menuIndex);
            if (original instanceof DisabledHotbarSlot) {
                continue;
            }

            if (original.container == inventory
                && FiveSlotHotbarRules.isRemovedHotbarSlot(original.getSlotIndex())) {
                menu.slots.set(menuIndex, new DisabledHotbarSlot(original));
            }
        }
    }

    @Override
    public boolean isActive() {
        return false;
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }
}
