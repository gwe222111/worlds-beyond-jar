package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * One half of a disassembled Simply Swords weapon.
 *
 * The complete original ItemStack is copied into both parts. This intentionally
 * preserves enchantments, damage, custom names, sockets, awakening data and
 * other mod-owned NBT so the weapon can be reconstructed without a hard
 * dependency on Simply Swords classes.
 */
public final class SwordPartItem extends Item {
    public static final String ORIGINAL_WEAPON_TAG = "WorldsBeyondOriginalWeapon";

    public enum Part {
        BLADE,
        HILT
    }

    private final Part part;

    public SwordPartItem(Properties properties, Part part) {
        super(properties.stacksTo(1));
        this.part = part;
    }

    public Part part() {
        return part;
    }

    public static void storeOriginal(ItemStack part, ItemStack original) {
        if (part == null || part.isEmpty() || original == null || original.isEmpty()) return;
        part.getOrCreateTag().put(ORIGINAL_WEAPON_TAG, original.save(new CompoundTag()));
    }

    public static CompoundTag originalData(ItemStack part) {
        if (part == null || part.isEmpty() || !part.hasTag()
            || !part.getTag().contains(ORIGINAL_WEAPON_TAG, 10)) {
            return null;
        }
        return part.getTag().getCompound(ORIGINAL_WEAPON_TAG).copy();
    }

    public static ItemStack readOriginal(ItemStack part) {
        CompoundTag data = originalData(part);
        return data == null ? ItemStack.EMPTY : ItemStack.of(data);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        ItemStack original = readOriginal(stack);
        if (!original.isEmpty()) {
            tooltip.add(Component.translatable(
                "tooltip.worldsbeyond.sword_part.original", original.getHoverName())
                .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.worldsbeyond.sword_part.reassemble")
            .withStyle(ChatFormatting.GRAY));
    }
}
