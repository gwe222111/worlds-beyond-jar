package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Reversible component of a Dungeons & Combat weapon or pickaxe. */
public final class DungeonsCombatPartItem extends Item {
    public static final String ORIGINAL_EQUIPMENT_TAG = "WorldsBeyondOriginalDungeonsCombatEquipment";
    public enum Part { WEAPON_WORKING_PART, WEAPON_HANDLE, PICKAXE_HEAD, PICKAXE_HANDLE }
    private final Part part;

    public DungeonsCombatPartItem(Properties properties, Part part) {
        super(properties.stacksTo(1));
        this.part = part;
    }
    public Part part() { return part; }

    public static void storeOriginal(ItemStack part, ItemStack original) {
        if (part == null || part.isEmpty() || original == null || original.isEmpty()) return;
        part.getOrCreateTag().put(ORIGINAL_EQUIPMENT_TAG, original.save(new CompoundTag()));
    }
    public static CompoundTag originalData(ItemStack part) {
        if (part == null || part.isEmpty() || !part.hasTag()
            || !part.getTag().contains(ORIGINAL_EQUIPMENT_TAG, 10)) return null;
        return part.getTag().getCompound(ORIGINAL_EQUIPMENT_TAG).copy();
    }
    public static ItemStack readOriginal(ItemStack part) {
        CompoundTag data = originalData(part);
        return data == null ? ItemStack.EMPTY : ItemStack.of(data);
    }
    @Override public void appendHoverText(ItemStack stack, Level level,
                                           List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        ItemStack original = readOriginal(stack);
        if (!original.isEmpty()) {
            tooltip.add(Component.translatable(
                "tooltip.worldsbeyond.dungeons_combat_part.original", original.getHoverName())
                .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.worldsbeyond.dungeons_combat_part.reassemble")
            .withStyle(ChatFormatting.GRAY));
    }
}
