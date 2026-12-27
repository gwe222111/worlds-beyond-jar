package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** Curios back-slot sheath that stores one weapon ItemStack without losing its NBT or durability. */
public final class WeaponSheathItem extends Item implements ICurioItem {
    public static final String STORED_WEAPON_TAG = "StoredWeapon";

    public WeaponSheathItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return "back".equals(slotContext.identifier());
    }

    @Override
    public boolean canSync(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public CompoundTag writeSyncData(SlotContext slotContext, ItemStack stack) {
        return stack.getOrCreateTag().copy();
    }

    @Override
    public void readSyncData(SlotContext slotContext, CompoundTag compound, ItemStack stack) {
        stack.setTag(compound.copy());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Ножны для оружия").withStyle(ChatFormatting.GOLD));
        if (stack.getTag() != null && stack.getTag().contains(STORED_WEAPON_TAG)) {
            ItemStack stored = ItemStack.of(stack.getTag().getCompound(STORED_WEAPON_TAG));
            if (!stored.isEmpty()) {
                tooltip.add(Component.literal("Внутри: " + stored.getHoverName().getString())
                    .withStyle(ChatFormatting.YELLOW));
                tooltip.add(Component.literal("Нажми H или используй /worldsbeyond weapon toggle, чтобы достать.")
                    .withStyle(ChatFormatting.GRAY));
                return;
            }
        }
        tooltip.add(Component.literal("Пустые. Возьми оружие в основную руку и нажми H.")
            .withStyle(ChatFormatting.GRAY));
    }
}
