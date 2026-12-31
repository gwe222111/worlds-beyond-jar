package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Independent Curios quiver. Its four compartments store full arrow ItemStacks;
 * they do not overlap with the four potion compartments inside weapon sheaths.
 */
public final class QuiverItem extends Item implements top.theillusivec4.curios.api.type.capability.ICurioItem {
    static final String STORAGE_TAG = "WorldsBeyondQuiver";
    static final String ARROWS_TAG = "Arrows";
    public static final int COMPARTMENTS = 4;
    public static final int COMPARTMENT_CAPACITY = 32;
    public static final int TOTAL_CAPACITY = COMPARTMENTS * COMPARTMENT_CAPACITY;

    public QuiverItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean isSupportedArrow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ArrowItem;
    }

    public static int clampCompartmentCount(int count) {
        return Math.max(0, Math.min(COMPARTMENT_CAPACITY, count));
    }

    /** Number of items that can safely move into one compartment. */
    static int transferAmount(int sourceCount, int compartmentCount) {
        int room = COMPARTMENT_CAPACITY - clampCompartmentCount(compartmentCount);
        return Math.min(Math.max(0, sourceCount), Math.max(0, room));
    }

    public static int storedCount(ItemStack quiver) {
        int total = 0;
        for (ItemStack stack : readContents(quiver)) total += stack.getCount();
        return total;
    }

    public static List<ItemStack> readContents(ItemStack quiver) {
        List<ItemStack> contents = new ArrayList<>();
        if (quiver == null || quiver.isEmpty() || !quiver.hasTag()) return contents;
        CompoundTag root = quiver.getTag();
        if (root == null || !root.contains(STORAGE_TAG, Tag.TAG_COMPOUND)) return contents;

        ListTag list = root.getCompound(STORAGE_TAG).getList(ARROWS_TAG, Tag.TAG_COMPOUND);
        for (int index = 0; index < list.size() && contents.size() < COMPARTMENTS; index++) {
            ItemStack stored = ItemStack.of(list.getCompound(index));
            if (!isSupportedArrow(stored)) continue;
            int count = clampCompartmentCount(stored.getCount());
            if (count <= 0) continue;
            stored.setCount(count);

            boolean merged = false;
            for (ItemStack existing : contents) {
                if (ItemStack.isSameItemSameTags(existing, stored)) {
                    int room = COMPARTMENT_CAPACITY - existing.getCount();
                    int moved = Math.min(room, stored.getCount());
                    if (moved > 0) {
                        existing.grow(moved);
                        stored.shrink(moved);
                    }
                    if (stored.isEmpty()) {
                        merged = true;
                        break;
                    }
                }
            }
            if (!merged && contents.size() < COMPARTMENTS) contents.add(stored);
        }
        return contents;
    }

    private static void writeContents(ItemStack quiver, List<ItemStack> contents) {
        if (quiver == null || quiver.isEmpty()) return;
        CompoundTag root = quiver.getOrCreateTag();
        ListTag list = new ListTag();
        for (ItemStack stack : contents) {
            if (!isSupportedArrow(stack) || stack.isEmpty()) continue;
            ItemStack safe = stack.copy();
            safe.setCount(clampCompartmentCount(safe.getCount()));
            if (!safe.isEmpty()) list.add(safe.save(new CompoundTag()));
        }
        if (list.isEmpty()) {
            root.remove(STORAGE_TAG);
        } else {
            CompoundTag storage = new CompoundTag();
            storage.put(ARROWS_TAG, list);
            root.put(STORAGE_TAG, storage);
        }
        if (root.isEmpty()) quiver.setTag(null);
    }

    /** Move arrow stacks from the main inventory into matching or empty compartments. */
    public static int storeFromInventory(Player player, ItemStack quiver) {
        if (player == null || quiver == null || quiver.isEmpty()) return 0;
        List<ItemStack> contents = readContents(quiver);
        int movedTotal = 0;

        for (int slot = 0; slot < 36; slot++) {
            ItemStack source = player.getInventory().getItem(slot);
            if (!isSupportedArrow(source)) continue;

            while (!source.isEmpty()) {
                ItemStack destination = null;
                for (ItemStack stored : contents) {
                    if (ItemStack.isSameItemSameTags(stored, source)
                        && stored.getCount() < COMPARTMENT_CAPACITY) {
                        destination = stored;
                        break;
                    }
                }

                if (destination == null && contents.size() < COMPARTMENTS) {
                    destination = source.copy();
                    destination.setCount(0);
                    contents.add(destination);
                }
                if (destination == null) break;

                int transfer = transferAmount(source.getCount(), destination.getCount());
                if (transfer <= 0) break;
                destination.grow(transfer);
                source.shrink(transfer);
                movedTotal += transfer;
            }
        }

        if (movedTotal > 0) {
            writeContents(quiver, contents);
            player.getInventory().setChanged();
        }
        return movedTotal;
    }

    /** Return as many stored arrows as fit in the player's inventory; keep every remainder. */
    public static int withdrawToInventory(Player player, ItemStack quiver) {
        if (player == null || quiver == null || quiver.isEmpty()) return 0;
        List<ItemStack> remainingContents = new ArrayList<>();
        int movedTotal = 0;

        for (ItemStack stored : readContents(quiver)) {
            ItemStack remaining = stored.copy();
            int before = remaining.getCount();
            player.getInventory().add(remaining);
            movedTotal += before - remaining.getCount();
            if (!remaining.isEmpty()) remainingContents.add(remaining);
        }

        if (movedTotal > 0) {
            writeContents(quiver, remainingContents);
            player.getInventory().setChanged();
        }
        return movedTotal;
    }

    /** Read one arrow without changing the saved quiver; used by the client prediction path. */
    public static ItemStack peekOne(ItemStack quiver) {
        List<ItemStack> contents = readContents(quiver);
        if (contents.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = contents.get(0).copy();
        result.setCount(1);
        return result;
    }

    /**
     * Move one stored arrow into a real player inventory slot and return that live stack.
     * Forge's LivingGetProjectileEvent then lets vanilla consume this very stack on a shot.
     * When a shot is cancelled or the bow is released too early, the arrow simply remains
     * in the inventory instead of being lost.
     */
    public static ItemStack moveOneToInventory(Player player, ItemStack quiver) {
        if (player == null || quiver == null || quiver.isEmpty()) return ItemStack.EMPTY;
        List<ItemStack> contents = readContents(quiver);
        if (contents.isEmpty()) return ItemStack.EMPTY;

        ItemStack stored = contents.get(0);
        ItemStack oneArrow = stored.copy();
        oneArrow.setCount(1);

        // Prefer merging with an identical arrow stack to avoid using a new inventory slot.
        for (int slot = 0; slot < 36; slot++) {
            ItemStack existing = player.getInventory().getItem(slot);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, oneArrow)
                || existing.getCount() >= existing.getMaxStackSize()) continue;
            existing.grow(1);
            stored.shrink(1);
            contents.removeIf(ItemStack::isEmpty);
            writeContents(quiver, contents);
            player.getInventory().setChanged();
            return existing;
        }

        // If no matching stack has room, use an empty main-inventory slot.
        for (int slot = 0; slot < 36; slot++) {
            if (!player.getInventory().getItem(slot).isEmpty()) continue;
            player.getInventory().setItem(slot, oneArrow);
            stored.shrink(1);
            contents.removeIf(ItemStack::isEmpty);
            writeContents(quiver, contents);
            player.getInventory().setChanged();
            return player.getInventory().getItem(slot);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack quiver = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            int moved = player.isShiftKeyDown()
                ? withdrawToInventory(player, quiver)
                : storeFromInventory(player, quiver);
            String message = player.isShiftKeyDown()
                ? "Из колчана возвращено стрел: " + moved + "."
                : "В колчан уложено стрел: " + moved + ".";
            serverPlayer.sendSystemMessage(Component.literal(message));
        }
        return InteractionResultHolder.sidedSuccess(quiver, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        List<ItemStack> contents = readContents(stack);
        tooltip.add(Component.translatable("tooltip.worldsbeyond.quiver.contents",
            storedCount(stack), TOTAL_CAPACITY).withStyle(ChatFormatting.GOLD));
        for (int index = 0; index < COMPARTMENTS; index++) {
            if (index < contents.size()) {
                ItemStack arrows = contents.get(index);
                tooltip.add(Component.literal((index + 1) + ". ")
                    .append(arrows.getHoverName())
                    .append(Component.literal(" × " + arrows.getCount()))
                    .withStyle(ChatFormatting.GRAY));
            } else {
                tooltip.add(Component.literal((index + 1) + ". —").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        for (int line = 1; line <= 3; line++) {
            tooltip.add(Component.translatable("item.worldsbeyond.quiver.tooltip." + line)
                .withStyle(ChatFormatting.GRAY));
        }
    }
}
