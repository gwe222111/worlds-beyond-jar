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
    public static final String HANDLE_PROFILE_TAG = "WorldsBeyondHandleProfile";
    public static final String GRIP_MATERIAL_TAG = "WorldsBeyondMagicGripMaterial";
    public static final String GRIP_ELEMENT_TAG = "WorldsBeyondMagicGripElement";

    public enum Part {
        BLADE("tooltip.worldsbeyond.forged_part.blade"),
        PICKAXE_HEAD("tooltip.worldsbeyond.forged_part.pickaxe_head"),
        WEAPON_HANDLE("tooltip.worldsbeyond.forged_part.weapon_handle"),
        PICKAXE_HANDLE("tooltip.worldsbeyond.forged_part.pickaxe_handle");

        private final String tooltipKey;
        Part(String tooltipKey) { this.tooltipKey = tooltipKey; }
        public String tooltipKey() { return tooltipKey; }
    }

    private final Part part;
    private final String handleProfileId;

    public DungeonsCombatPartItem(Properties properties, Part part) {
        this(properties, part, "");
    }

    public DungeonsCombatPartItem(Properties properties, Part part, String handleProfileId) {
        super(properties.stacksTo(1));
        this.part = part;
        this.handleProfileId = handleProfileId == null ? "" : handleProfileId;
    }

    public Part part() { return part; }
    public String handleProfileId() { return handleProfileId; }

    public static void setMagicGrip(ItemStack stack, String gripMaterialId, String element) {
        if (stack == null || stack.isEmpty()) return;
        CompoundTag tag = stack.getOrCreateTag();
        if (gripMaterialId == null || gripMaterialId.isBlank()) {
            tag.remove(GRIP_MATERIAL_TAG);
            tag.remove(GRIP_ELEMENT_TAG);
            return;
        }
        tag.putString(GRIP_MATERIAL_TAG, gripMaterialId);
        tag.putString(GRIP_ELEMENT_TAG, element == null ? "" : element);
    }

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
            DungeonsCombatHandleRules.GripSpec magicGrip =
                DungeonsCombatHandleRules.byId(stack.getTag().getString(GRIP_MATERIAL_TAG));
            if (magicGrip != null) {
                tooltip.add(Component.translatable("tooltip.worldsbeyond.forged_part.magic_grip",
                    Component.translatable("item.worldsbeyond.magic_grip." + magicGrip.id()),
                    Component.translatable("tooltip.worldsbeyond.element." + magicGrip.element()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }

        tooltip.add(Component.translatable("tooltip.worldsbeyond.forged_part.next_stage")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
