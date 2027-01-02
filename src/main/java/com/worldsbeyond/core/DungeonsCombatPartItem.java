package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A rough forged blade, pickaxe head or fitted handle awaiting final assembly. */
public final class DungeonsCombatPartItem extends Item {
    public static final String MATERIAL_TAG = "WorldsBeyondForgingMaterial";
    public static final String STAGE_TAG = "WorldsBeyondForgingStage";
    public static final String TARGET_ITEM_TAG = "WorldsBeyondForgingTarget";
    public static final String HANDLE_MATERIAL_TAG = "WorldsBeyondHandleMaterial";
    public static final String HANDLE_GRIP_TAG = "WorldsBeyondHandleGrip";

    public enum Part {
        BLADE("tooltip.worldsbeyond.forged_part.blade"),
        WEAPON_WORKING_PART("tooltip.worldsbeyond.forged_part.working_part"),
        PICKAXE_HEAD("tooltip.worldsbeyond.forged_part.pickaxe_head"),
        WEAPON_HANDLE("tooltip.worldsbeyond.forged_part.weapon_handle"),
        PICKAXE_HANDLE("tooltip.worldsbeyond.forged_part.pickaxe_handle");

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
        return stack == null || stack.isEmpty() || !stack.hasTag()
            ? "" : stack.getTag().getString(MATERIAL_TAG);
    }

    public static void setTarget(ItemStack stack, String targetItemId) {
        if (stack == null || stack.isEmpty() || targetItemId == null || targetItemId.isBlank()) return;
        stack.getOrCreateTag().putString(TARGET_ITEM_TAG, targetItemId);
    }

    public static String getTarget(ItemStack stack) {
        return stack == null || stack.isEmpty() || !stack.hasTag()
            ? "" : stack.getTag().getString(TARGET_ITEM_TAG);
    }

    public static void setHandleMaterials(ItemStack stack, String materialId, String gripId) {
        if (stack == null || stack.isEmpty()) return;
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(HANDLE_MATERIAL_TAG, materialId == null ? "" : materialId);
        tag.putString(HANDLE_GRIP_TAG, gripId == null ? "" : gripId);
        tag.putString(STAGE_TAG, "handle_forged");
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(part.tooltipKey()).withStyle(ChatFormatting.GOLD));

        String target = getTarget(stack);
        if (!target.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.worldsbeyond.forged_part.target", target)
                .withStyle(ChatFormatting.AQUA));
        }

        String material = getMaterial(stack);
        if (!material.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.worldsbeyond.forged_part.material", material)
                .withStyle(ChatFormatting.GRAY));
        }

        if (stack.hasTag()) {
            String handleMaterial = stack.getTag().getString(HANDLE_MATERIAL_TAG);
            String grip = stack.getTag().getString(HANDLE_GRIP_TAG);
            if (!handleMaterial.isEmpty()) {
                tooltip.add(Component.translatable("tooltip.worldsbeyond.forged_part.handle_material",
                    handleMaterial, grip).withStyle(ChatFormatting.GRAY));
            }
        }

        tooltip.add(Component.translatable("tooltip.worldsbeyond.forged_part.next_stage")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
