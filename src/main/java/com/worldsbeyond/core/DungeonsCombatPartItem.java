package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A rough forged weapon blade, weapon working part or pickaxe head. */
public final class DungeonsCombatPartItem extends Item {
    public static final String MATERIAL_TAG = "WorldsBeyondForgingMaterial";
    public static final String STAGE_TAG = "WorldsBeyondForgingStage";

    public enum Part {
        BLADE("tooltip.worldsbeyond.forged_part.blade"),
        WEAPON_WORKING_PART("tooltip.worldsbeyond.forged_part.working_part"),
        PICKAXE_HEAD("tooltip.worldsbeyond.forged_part.pickaxe_head");

        private final String tooltipKey;
        Part(String tooltipKey) { this.tooltipKey = tooltipKey; }
        public String tooltipKey() { return tooltipKey; }
    }

    private final Part part;

    public DungeonsCombatPartItem(Properties properties, Part part) {
        super(properties.stacksTo(1));
        this.part = part;
    }

    public Part part() { return part; }

    public static void setMaterial(ItemStack stack, String materialId) {
        if (stack == null || stack.isEmpty() || materialId == null || materialId.isBlank()) return;
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(MATERIAL_TAG, materialId);
        tag.putString(STAGE_TAG, "rough_forged");
    }

    public static String getMaterial(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return "";
        return stack.getTag().getString(MATERIAL_TAG);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(part.tooltipKey()).withStyle(ChatFormatting.GOLD));
        String material = getMaterial(stack);
        if (!material.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.worldsbeyond.forged_part.material", material)
                .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.worldsbeyond.forged_part.next_stage")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
