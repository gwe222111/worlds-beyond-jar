package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

/** Server-authoritative four-cell potion inventory and live equipment status. */
public final class WeaponSheathMenu extends AbstractContainerMenu {
    private static final int POTION_CELLS = 4;
    private static final int DATA_COUNT = 12;

    private final Inventory playerInventory;
    private final SimpleContainer potionStorage = new SimpleContainer(POTION_CELLS);
    private final ContainerData data = new SimpleContainerData(DATA_COUNT);
    private final String curioIdentifier;
    private final int curioIndex;
    private boolean loading;

    /** Client constructor; the server supplies the exact equipped Curios slot. */
    public WeaponSheathMenu(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
        this(containerId, inventory, buffer.readUtf(64), buffer.readVarInt(), false);
    }

    /** Server constructor used by NetworkHooks.openScreen. */
    public WeaponSheathMenu(int containerId, Inventory inventory, String identifier, int index) {
        this(containerId, inventory, identifier, index, true);
    }

    private WeaponSheathMenu(int containerId, Inventory inventory,
                             String identifier, int index, boolean serverSide) {
        super(WorldsBeyondMenus.WEAPON_SHEATH.get(), containerId);
        this.playerInventory = inventory;
        this.curioIdentifier = identifier == null ? "body" : identifier;
        this.curioIndex = Math.max(0, index);

        potionStorage.startOpen(inventory.player);

        if (serverSide && inventory.player instanceof ServerPlayer player) {
            loadPotionSlots(player);
            potionStorage.addListener(container -> savePotionSlots(player));
        }

        for (int slot = 0; slot < POTION_CELLS; slot++) {
            addSlot(new Slot(potionStorage, slot, 8 + slot * 22, 32) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof PotionItem;
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    return Math.max(16, Math.min(64, data.get(0)));
                }

                @Override
                public ItemStack safeInsert(ItemStack stack, int amount) {
                    if (stack.isEmpty() || !mayPlace(stack)) return stack;
                    int capacity = getMaxStackSize(stack);
                    ItemStack present = getItem();
                    if (present.isEmpty()) {
                        int moved = Math.min(Math.min(amount, capacity), stack.getCount());
                        ItemStack placed = stack.copy();
                        placed.setCount(moved);
                        set(placed);
                        stack.shrink(moved);
                        return stack;
                    }
                    if (!ItemStack.isSameItemSameTags(present, stack)) return stack;
                    int moved = Math.min(Math.min(amount, capacity - present.getCount()), stack.getCount());
                    if (moved <= 0) return stack;
                    present.grow(moved);
                    stack.shrink(moved);
                    setChanged();
                    return stack;
                }
            });
        }

        // Player inventory (three rows) and hotbar.
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                    8 + column * 18, 130 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 188));
        }

        addDataSlots(data);
        if (serverSide && inventory.player instanceof ServerPlayer player) {
            refreshStatus(player);
        } else {
            data.set(0, 16);
        }
    }

    public int status(int index) {
        return index >= 0 && index < DATA_COUNT ? data.get(index) : 0;
    }

    @Override
    public void broadcastChanges() {
        if (playerInventory.player instanceof ServerPlayer player) refreshStatus(player);
        super.broadcastChanges();
    }

    private void refreshStatus(ServerPlayer player) {
        SlotResult found = findSheath(player).orElse(null);
        if (found == null) {
            for (int i = 0; i < DATA_COUNT; i++) data.set(i, 0);
            data.set(2, -1);
            data.set(3, -1);
            return;
        }
        ItemStack sheath = found.stack();
        WeaponSheathItem sheathItem = (WeaponSheathItem) sheath.getItem();
        ItemStack primaryWeapon = readStoredWeapon(sheath, WeaponSheathItem.STORED_WEAPON_TAG);
        ItemStack secondaryWeapon = readStoredWeapon(sheath, WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
        ItemStack statusWeapon = !primaryWeapon.isEmpty() ? primaryWeapon : secondaryWeapon;
        int primaryDirt = primaryWeapon.isEmpty() ? 0 : WeaponDurabilitySystem.getWeaponDirt(primaryWeapon);
        int secondaryDirt = secondaryWeapon.isEmpty() ? 0 : WeaponDurabilitySystem.getWeaponDirt(secondaryWeapon);
        data.set(0, sheathItem.potionStackCapacityPerSlot(sheath));
        data.set(1, WeaponSheathService.countArrows(player));
        data.set(2, loadedProjectileCount(statusWeapon));
        data.set(3, WeaponSheathService.reloadRemainingSeconds(statusWeapon));
        data.set(4, DivineSkillIntegrations.remainingPatronAbilityCooldownSeconds(player));
        data.set(5, combinedWeaponDirt(primaryDirt, secondaryDirt));
        data.set(6, WeaponSheathItem.fabricDirt(sheath));
        data.set(7, 100 - WeaponSheathItem.sheathWear(sheath));
        data.set(8, WeaponSheathItem.upgradeLevel(sheath));
        data.set(9, WeaponSheathItem.hasPairedWeaponMount(sheath) ? 2 : 1);
        data.set(10, hasStoredWeapon(sheath, WeaponSheathItem.STORED_WEAPON_TAG) ? 1 : 0);
        data.set(11, hasStoredWeapon(sheath, WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG) ? 1 : 0);
    }

    private static int loadedProjectileCount(ItemStack weapon) {
        if (weapon.isEmpty() || !(weapon.getItem() instanceof CrossbowItem)) return -1;
        if (!weapon.hasTag()) return 0;
        return weapon.getTag().getList("ChargedProjectiles", Tag.TAG_COMPOUND).size();
    }

    private static boolean hasStoredWeapon(ItemStack sheath, String key) {
        return WeaponSheathItem.hasStoredWeapon(sheath, key);
    }

    static int combinedWeaponDirt(int primaryDirt, int secondaryDirt) {
        int primary = Math.max(0, Math.min(100, primaryDirt));
        int secondary = Math.max(0, Math.min(100, secondaryDirt));
        return Math.max(primary, secondary);
    }

    private static ItemStack readStoredWeapon(ItemStack sheath, String key) {
        if (!WeaponSheathItem.hasStoredWeapon(sheath, key)) return ItemStack.EMPTY;
        return ItemStack.of(sheath.getTag().getCompound(key).copy());
    }

    private void loadPotionSlots(ServerPlayer player) {
        SlotResult found = findSheath(player).orElse(null);
        if (found == null || !found.stack().hasTag()) return;
        ListTag slots = found.stack().getTag().getList(WeaponSheathItem.POTION_SLOTS_TAG, Tag.TAG_COMPOUND);
        loading = true;
        for (int slot = 0; slot < POTION_CELLS && slot < slots.size(); slot++) {
            ItemStack stack = ItemStack.of(slots.getCompound(slot));
            if (!stack.isEmpty() && stack.getItem() instanceof PotionItem) {
                potionStorage.setItem(slot, stack);
            }
        }
        loading = false;
    }

    private void savePotionSlots(ServerPlayer player) {
        if (loading || player.level().isClientSide()) return;
        SlotResult found = findSheath(player).orElse(null);
        if (found == null) return;
        ItemStack replacement = found.stack().copy();
        ListTag slots = new ListTag();
        for (int slot = 0; slot < POTION_CELLS; slot++) {
            slots.add(potionStorage.getItem(slot).save(new CompoundTag()));
        }
        replacement.getOrCreateTag().put(WeaponSheathItem.POTION_SLOTS_TAG, slots);
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler != null) {
            handler.setEquippedCurio(curioIdentifier, curioIndex, replacement);
        }
    }

    private Optional<SlotResult> findSheath(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return Optional.empty();
        return handler.findFirstCurio(stack -> stack.getItem() instanceof WeaponSheathItem)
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
        if (index < POTION_CELLS) {
            if (!moveItemStackTo(source, POTION_CELLS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (source.getItem() instanceof PotionItem) {
            if (!storePotionIntoCompartments(source)) return ItemStack.EMPTY;
        } else if (index < POTION_CELLS + 27) {
            if (!moveItemStackTo(source, POTION_CELLS + 27, slots.size(), false)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(source, POTION_CELLS, POTION_CELLS + 27, false)) return ItemStack.EMPTY;
        }

        if (source.isEmpty()) sourceSlot.set(ItemStack.EMPTY);
        else sourceSlot.setChanged();
        if (source.getCount() == original.getCount()) return ItemStack.EMPTY;
        sourceSlot.onTake(player, source);
        return original;
    }

    /** Merge single potion items into the four larger custom-capacity cells. */
    private boolean storePotionIntoCompartments(ItemStack source) {
        if (source.isEmpty() || !(source.getItem() instanceof PotionItem)) return false;
        int capacity = Math.max(16, Math.min(64, data.get(0)));
        boolean changed = false;
        for (int slot = 0; slot < POTION_CELLS && !source.isEmpty(); slot++) {
            ItemStack present = potionStorage.getItem(slot);
            if (present.isEmpty() || !ItemStack.isSameItemSameTags(present, source)) continue;
            int moved = Math.min(capacity - present.getCount(), source.getCount());
            if (moved > 0) {
                present.grow(moved);
                source.shrink(moved);
                potionStorage.setChanged();
                changed = true;
            }
        }
        for (int slot = 0; slot < POTION_CELLS && !source.isEmpty(); slot++) {
            if (!potionStorage.getItem(slot).isEmpty()) continue;
            int moved = Math.min(capacity, source.getCount());
            ItemStack placed = source.copy();
            placed.setCount(moved);
            potionStorage.setItem(slot, placed);
            source.shrink(moved);
            changed = true;
        }
        return changed;
    }

    @Override
    public boolean stillValid(Player player) {
        if (!player.isAlive()) return false;
        if (!(player instanceof ServerPlayer serverPlayer)) return true;
        return findSheath(serverPlayer).isPresent();
    }

    @Override
    public void removed(Player player) {
        if (player instanceof ServerPlayer serverPlayer) savePotionSlots(serverPlayer);
        super.removed(player);
        potionStorage.stopOpen(player);
    }
}
