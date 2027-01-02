package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A heated form of a metal ingot; the exact source material ID is preserved. */
public final class HeatedMetalIngotItem extends Item {
    private final String sourceMaterialId;

    public HeatedMetalIngotItem(Properties properties, String sourceMaterialId) {
        super(properties.stacksTo(64));
        this.sourceMaterialId = sourceMaterialId;
    }

    public String sourceMaterialId() { return sourceMaterialId; }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.worldsbeyond.heated_ingot.source", sourceMaterialId)
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.heated_ingot.use")
            .withStyle(ChatFormatting.GOLD));
    }
}
