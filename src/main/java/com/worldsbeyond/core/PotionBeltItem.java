package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.ArrayList;
import java.util.List;

/** A separate Curios belt with four individually addressable drinkable-potion pockets. */
public final class PotionBeltItem extends Item implements ICurioItem {
    static final String STORAGE_TAG = "WorldsBeyondPotionBelt";
    static final String POCKETS_TAG = "Pockets";
    public static final int POCKET_COUNT = PotionBeltRules.POCKET_COUNT;

    public PotionBeltItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** Keep the belt equipped while its storage menu is open. */
    @Override
    public boolean canUnequip(top.theillusivec4.curios.api.SlotContext slotContext, ItemStack stack) {
        return !(slotContext.entity() instanceof net.minecraft.world.entity.player.Player player)
            || !(player.containerMenu instanceof PotionBeltMenu);
    }

    public static boolean isDrinkablePotion(ItemStack stack) {
        return stack != null && !stack.isEmpty()
            && stack.getItem() instanceof PotionItem
            && !(stack.getItem() instanceof ThrowablePotionItem);
    }

    public static boolean isValidPocket(int pocket) {
        return PotionBeltRules.isValidPocket(pocket);
    }

    /** Reads a full, independent stack for each pocket, preserving potion type and custom NBT. */
    public static List<ItemStack> readPockets(ItemStack belt) {
        List<ItemStack> pockets = new ArrayList<>(POCKET_COUNT);
        for (int i = 0; i < POCKET_COUNT; i++) pockets.add(ItemStack.EMPTY);
        if (belt == null || belt.isEmpty() || !belt.hasTag()) return pockets;
        CompoundTag root = belt.getTag();
        if (root == null || !root.contains(STORAGE_TAG, Tag.TAG_COMPOUND)) return pockets;

        ListTag list = root.getCompound(STORAGE_TAG).getList(POCKETS_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(POCKET_COUNT, list.size()); i++) {
            ItemStack potion = ItemStack.of(list.getCompound(i));
            if (isDrinkablePotion(potion)) {
                potion.setCount(1);
                pockets.set(i, potion);
            }
        }
        return pockets;
    }

    public static ItemStack getPocket(ItemStack belt, int pocket) {
        if (!isValidPocket(pocket)) return ItemStack.EMPTY;
        return readPockets(belt).get(pocket);
    }

    public static void setPocket(ItemStack belt, int pocket, ItemStack potion) {
        if (belt == null || belt.isEmpty() || !isValidPocket(pocket)) return;
        List<ItemStack> pockets = readPockets(belt);
        if (potion == null || potion.isEmpty()) {
            pockets.set(pocket, ItemStack.EMPTY);
        } else if (isDrinkablePotion(potion)) {
            ItemStack copy = potion.copy();
            copy.setCount(1);
            pockets.set(pocket, copy);
        } else {
            return;
        }
        writePockets(belt, pockets);
    }

    private static ItemStack copyOne(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    private static void writePockets(ItemStack belt, List<ItemStack> pockets) {
        CompoundTag root = belt.getOrCreateTag();
        ListTag list = new ListTag();
        for (ItemStack potion : pockets) {
            list.add(potion.isEmpty() ? new CompoundTag() : potion.copyWithCount(1).save(new CompoundTag()));
        }
        boolean any = pockets.stream().anyMatch(stack -> !stack.isEmpty());
        if (any) {
            CompoundTag storage = new CompoundTag();
            storage.put(POCKETS_TAG, list);
            root.put(STORAGE_TAG, storage);
        } else {
            root.remove(STORAGE_TAG);
        }
        if (root.isEmpty()) belt.setTag(null);
    }

    public static int occupiedPockets(ItemStack belt) {
        int occupied = 0;
        for (ItemStack potion : readPockets(belt)) if (!potion.isEmpty()) occupied++;
        return occupied;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.worldsbeyond.potion_belt.contents",
            occupiedPockets(stack), POCKET_COUNT).withStyle(ChatFormatting.GOLD));
        List<ItemStack> pockets = readPockets(stack);
        for (int index = 0; index < POCKET_COUNT; index++) {
            ItemStack potion = pockets.get(index);
            Component line = Component.literal((index + 1) + ". ");
            line = potion.isEmpty() ? line.append(Component.literal("—"))
                : line.append(potion.getHoverName());
            tooltip.add(line.withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.worldsbeyond.potion_belt.tooltip.1")
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.worldsbeyond.potion_belt.tooltip.2")
            .withStyle(ChatFormatting.GRAY));
    }
}
