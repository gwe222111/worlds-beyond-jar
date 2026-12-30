package com.worldsbeyond.core;

import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * Keeps the authoritative selected slot inside the five active quick-access
 * cells and migrates contents out of the four removed legacy hotbar slots.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class FiveSlotHotbarServerEvents {
    private static final int MIGRATION_INTERVAL_TICKS = 20;

    private FiveSlotHotbarServerEvents() {
    }

    /**
     * Block the four removed player-inventory slots in a newly opened server
     * menu immediately, before the next player tick.
     */
    @SubscribeEvent
    public static void hideRemovedSlotsInOpenedMenu(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DisabledHotbarSlot.hideInMenu(event.getContainer(), player.getInventory());
        }
    }

    /**
     * Moves stacks from removed indices 5-8 into compatible or empty main
     * inventory slots (indices 9-35). Any remainder is left untouched in its
     * original slot and retried later, so a full inventory never destroys items.
     */
    private static void moveRemovedHotbarStacksToMainInventory(ServerPlayer player) {
        var inventory = player.getInventory();

        for (int sourceIndex = FiveSlotHotbarRules.SLOT_COUNT;
             sourceIndex < FiveSlotHotbarRules.VANILLA_HOTBAR_SIZE; sourceIndex++) {
            ItemStack source = inventory.getItem(sourceIndex);
            if (source.isEmpty()) {
                continue;
            }

            ItemStack remaining = source.copy();

            // Merge into matching stacks first to avoid wasting empty slots.
            for (int targetIndex = 9;
                 targetIndex < inventory.getContainerSize() && !remaining.isEmpty();
                 targetIndex++) {
                ItemStack target = inventory.getItem(targetIndex);
                if (target.isEmpty() || !ItemStack.isSameItemSameTags(target, remaining)) {
                    continue;
                }

                int limit = Math.min(target.getMaxStackSize(), inventory.getMaxStackSize());
                int capacity = Math.max(0, limit - target.getCount());
                if (capacity > 0) {
                    int moved = Math.min(capacity, remaining.getCount());
                    target.grow(moved);
                    remaining.shrink(moved);
                }
            }

            // Then fill empty main-inventory slots, respecting inventory limits.
            for (int targetIndex = 9;
                 targetIndex < inventory.getContainerSize() && !remaining.isEmpty();
                 targetIndex++) {
                if (!inventory.getItem(targetIndex).isEmpty()) {
                    continue;
                }

                int limit = Math.min(remaining.getMaxStackSize(), inventory.getMaxStackSize());
                if (limit <= 0) {
                    break;
                }

                int moved = Math.min(remaining.getCount(), limit);
                ItemStack placed = remaining.copy();
                placed.setCount(moved);
                inventory.setItem(targetIndex, placed);
                remaining.shrink(moved);
            }

            inventory.setItem(sourceIndex, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
        }
    }

    @SubscribeEvent
    public static void clampServerSelectedSlot(TickEvent.PlayerTickEvent event) {
        if (event.side != LogicalSide.SERVER || event.phase != TickEvent.Phase.END
            || !(event.player instanceof ServerPlayer player)) {
            return;
        }

        // Apply the server-side slot wrapper to the active menu as well. This
        // prevents shift-click and other server-side quick-move logic from
        // putting new items back into the four removed cells.
        DisabledHotbarSlot.hideInMenu(player.containerMenu, player.getInventory());

        // Selection is inexpensive and must remain authoritative every tick.
        int current = player.getInventory().selected;
        int allowed = FiveSlotHotbarRules.clampSelectedSlot(current);
        if (current != allowed) {
            player.getInventory().selected = allowed;
            player.connection.send(new ClientboundSetCarriedItemPacket(allowed));
        }

        // Inventory migration needs no per-tick scan; once per second is enough
        // to catch legacy data and stacks inserted by other mods.
        if (player.tickCount % MIGRATION_INTERVAL_TICKS == 0) {
            moveRemovedHotbarStacksToMainInventory(player);
        }
    }
}
