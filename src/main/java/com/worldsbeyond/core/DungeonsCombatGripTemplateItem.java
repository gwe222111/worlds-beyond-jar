package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Single-use pattern for forging a weapon grip, optionally infused with a magical focus. */
public final class DungeonsCombatGripTemplateItem extends Item {
    public static final String GRIP_ID_TAG = "WorldsBeyondGripTemplateId";
    public static final String GRIP_SOURCE_TAG = "WorldsBeyondGripTemplateSource";
    public static final String GRIP_ELEMENT_TAG = "WorldsBeyondGripTemplateElement";

    public DungeonsCombatGripTemplateItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static DungeonsCombatHandleRules.GripSpec gripSpec(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return null;
        return DungeonsCombatHandleRules.byId(stack.getTag().getString(GRIP_ID_TAG));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        DungeonsCombatHandleRules.GripSpec grip = gripSpec(stack);
        if (grip == null) {
            tooltip.add(Component.translatable("tooltip.worldsbeyond.grip_template.blank")
                .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.worldsbeyond.grip_template.infuse")
                .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.translatable("tooltip.worldsbeyond.grip_template.infused",
            Component.translatable("item.worldsbeyond.magic_grip." + grip.id()),
            Component.translatable("tooltip.worldsbeyond.element." + grip.element()))
            .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.grip_template.one_use")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
