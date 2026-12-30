package com.worldsbeyond.core;

import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * Keeps the authoritative selected slot inside the five active quick-access
 * cells, even if a client tries to select one of the four reserve slots.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class FiveSlotHotbarServerEvents {
    private FiveSlotHotbarServerEvents() {
    }

    /**
     * Moves any stacks left in removed hotbar indices 5-8 into the main
     * inventory (indices 9-35). If the main inventory is full, the remainder
     * stays safely in its original slot and is retried on a later tick.
     */
    private static void moveRemovedHotbarStacksToMainInventory(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int sourceIndex = FiveSlotHotbarRules.SLOT_COUNT; sourceIndex < 9; sourceIndex++) {
            ItemStack source = inventory.getItem(sourceIndex);
            if (source.isEmpty()) {
                continue;
            }

            ItemStack remaining = source.copy();

            // First merge with matching stacks in the main inventory.
            for (int targetIndex = 9; targetIndex < inventory.getContainerSize()
                && !remaining.isEmpty(); targetIndex++) {
                ItemStack target = inventory.getItem(targetIndex);
                if (!target.isEmpty() && ItemStack.isSameItemSameTags(target, remaining)) {
                    int capacity = Math.min(target.getMaxStackSize(), inventory.getMaxStackSize())
                        - target.getCount();
                    if (capacity > 0) {
                        int moved = Math.min(capacity, remaining.getCount());
                        target.grow(moved);
                        remaining.shrink(moved);
                    }
                }
            }

            // Then fill empty main-inventory slots.
            for (int targetIndex = 9; targetIndex < inventory.getContainerSize()
                && !remaining.isEmpty(); targetIndex++) {
                if (inventory.getItem(targetIndex).isEmpty()) {
                    int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                    ItemStack placed = remaining.copy();
                    placed.setCount(moved);
                    inventory.setItem(targetIndex, placed);
                    remaining.shrink(moved);
                }
            }

            inventory.setItem(sourceIndex, remaining);
        }
    }

    @SubscribeEvent
    public static void clampServerSelectedSlot(TickEvent.PlayerTickEvent event) {
        if (event.side != LogicalSide.SERVER || event.phase != TickEvent.Phase.END
            || !(event.player instanceof ServerPlayer player)) {
            return;
        }

        moveRemovedHotbarStacksToMainInventory(player);

        int current = player.getInventory().selected;
        int allowed = FiveSlotHotbarRules.clampSelectedSlot(current);
        if (current != allowed) {
            player.getInventory().selected = allowed;
            player.connection.send(new ClientboundSetHeldSlotPacket(allowed));
        }
    }
}
