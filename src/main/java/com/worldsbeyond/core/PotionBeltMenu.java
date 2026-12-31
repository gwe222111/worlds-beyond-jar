package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

public final class PotionBeltMenu extends AbstractContainerMenu {
    private static final int POCKETS = PotionBeltItem.POCKET_COUNT;
    private final Inventory playerInventory;
    private final SimpleContainer storage = new SimpleContainer(POCKETS);
    private final String curioIdentifier;
    private final int curioIndex;
    private boolean loading;

    public PotionBeltMenu(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
        this(containerId, inventory, buffer.readUtf(64), buffer.readVarInt(), false);
    }

    public PotionBeltMenu(int containerId, Inventory inventory, String identifier, int index) {
        this(containerId, inventory, identifier, index, true);
    }

    private PotionBeltMenu(int containerId, Inventory inventory, String identifier,
                           int index, boolean serverSide) {
        super(WorldsBeyondMenus.POTION_BELT.get(), containerId);
        playerInventory = inventory;
        curioIdentifier = identifier == null ? PotionBeltCuriosCompat.SLOT_ID : identifier;
        curioIndex = Math.max(0, index);
        storage.startOpen(inventory.player);
        if (serverSide && inventory.player instanceof ServerPlayer player) {
            loadPockets(player);
            storage.addListener(container -> savePockets(player));
        }

        for (int pocket = 0; pocket < POCKETS; pocket++) {
            addSlot(new Slot(storage, pocket, 8 + pocket * 22, 34) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return PotionBeltItem.isDrinkablePotion(stack);
                }
                @Override public int getMaxStackSize() { return 1; }
                @Override public int getMaxStackSize(ItemStack stack) { return 1; }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                    8 + column * 18, 98 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 156));
        }
    }

    private void loadPockets(ServerPlayer player) {
        SlotResult found = findBelt(player).orElse(null);
        if (found == null) return;
        loading = true;
        var pockets = PotionBeltItem.readPockets(found.stack());
        for (int i = 0; i < POCKETS; i++) storage.setItem(i, pockets.get(i));
        loading = false;
    }

    private void savePockets(ServerPlayer player) {
        if (loading || player.level().isClientSide()) return;
        SlotResult found = findBelt(player).orElse(null);
        if (found == null) {
            // Recover safely if another system forcibly removes the belt while the menu is open.
            loading = true;
            for (int i = 0; i < POCKETS; i++) {
                ItemStack remainder = storage.getItem(i).copy();
                storage.setItem(i, ItemStack.EMPTY);
                if (!remainder.isEmpty()
                    && !player.getInventory().add(remainder)
                    && !remainder.isEmpty()) {
                    player.drop(remainder, false);
                }
            }
            loading = false;
            return;
        }
        ItemStack replacement = found.stack().copy();
        for (int i = 0; i < POCKETS; i++) {
            PotionBeltItem.setPocket(replacement, i, storage.getItem(i));
        }
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler != null) handler.setEquippedCurio(curioIdentifier, curioIndex, replacement);
    }

    private Optional<SlotResult> findBelt(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return Optional.empty();
        return handler.findFirstCurio(stack -> stack.getItem() instanceof PotionBeltItem)
            .filter(result -> curioIdentifier.equals(result.slotContext().identifier())
                && curioIndex == result.slotContext().index());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot sourceSlot = slots.get(index);
        if (!sourceSlot.hasItem()) return ItemStack.EMPTY;
        ItemStack source = sourceSlot.getItem();
        ItemStack original = source.copy();
        if (index < POCKETS) {
            if (!moveItemStackTo(source, POCKETS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (PotionBeltItem.isDrinkablePotion(source)) {
            if (!moveItemStackTo(source, 0, POCKETS, false)) return ItemStack.EMPTY;
        } else if (index < POCKETS + 27) {
            if (!moveItemStackTo(source, POCKETS + 27, slots.size(), false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(source, POCKETS, POCKETS + 27, false)) {
            return ItemStack.EMPTY;
        }
        if (source.isEmpty()) sourceSlot.set(ItemStack.EMPTY);
        else sourceSlot.setChanged();
        if (source.getCount() == original.getCount()) return ItemStack.EMPTY;
        sourceSlot.onTake(player, source);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (!player.isAlive()) return false;
        return !(player instanceof ServerPlayer serverPlayer) || findBelt(serverPlayer).isPresent();
    }

    @Override
    public void removed(Player player) {
        if (player instanceof ServerPlayer serverPlayer) savePockets(serverPlayer);
        super.removed(player);
        storage.stopOpen(player);
    }
}
