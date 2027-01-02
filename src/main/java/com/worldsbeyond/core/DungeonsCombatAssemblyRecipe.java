package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/** Final stage: join the exact matching forged blade/pickaxe head and its handle. */
public final class DungeonsCombatAssemblyRecipe extends CustomRecipe {
    public DungeonsCombatAssemblyRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        return findInputs(inventory) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        Inputs inputs = findInputs(inventory);
        if (inputs == null) return ItemStack.EMPTY;

        ResourceLocation targetId = ResourceLocation.tryParse(
            DungeonsCombatPartItem.getTarget(inputs.workingPart()));
        if (targetId == null) return ItemStack.EMPTY;

        var targetItem = ForgeRegistries.ITEMS.getValue(targetId);
        if (targetItem == null || targetItem == net.minecraft.world.item.Items.AIR) {
            return ItemStack.EMPTY;
        }

        ItemStack result = new ItemStack(targetItem);
        CompoundTag tag = result.getOrCreateTag();
        tag.putString(DungeonsCombatPartItem.MATERIAL_TAG,
            DungeonsCombatPartItem.getMaterial(inputs.workingPart()));
        tag.putString(DungeonsCombatPartItem.HANDLE_MATERIAL_TAG,
            inputs.handle().getTag().getString(DungeonsCombatPartItem.HANDLE_MATERIAL_TAG));
        tag.putString(DungeonsCombatPartItem.HANDLE_GRIP_TAG,
            inputs.handle().getTag().getString(DungeonsCombatPartItem.HANDLE_GRIP_TAG));
        tag.putString(DungeonsCombatPartItem.HANDLE_PROFILE_TAG,
            ((DungeonsCombatPartItem) inputs.handle().getItem()).handleProfileId());
        tag.putString(DungeonsCombatPartItem.GRIP_MATERIAL_TAG,
            inputs.handle().getTag().getString(DungeonsCombatPartItem.GRIP_MATERIAL_TAG));
        tag.putString(DungeonsCombatPartItem.GRIP_ELEMENT_TAG,
            inputs.handle().getTag().getString(DungeonsCombatPartItem.GRIP_ELEMENT_TAG));
        tag.putString(DungeonsCombatPartItem.STAGE_TAG, "assembled");
        tag.putString(DungeonsCombatPartItem.TARGET_ITEM_TAG, targetId.toString());
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inventory) {
        return NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorldsBeyondRecipes.DUNGEONS_COMBAT_ASSEMBLY.get();
    }

    private Inputs findInputs(CraftingContainer inventory) {
        ItemStack workingPart = ItemStack.EMPTY;
        ItemStack handle = ItemStack.EMPTY;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            if (stack.getCount() != 1 || !(stack.getItem() instanceof DungeonsCombatPartItem part)) {
                return null;
            }

            if (part.part() == DungeonsCombatPartItem.Part.BLADE
                || part.part() == DungeonsCombatPartItem.Part.PICKAXE_HEAD) {
                if (!workingPart.isEmpty()) return null;
                workingPart = stack;
            } else if (part.part() == DungeonsCombatPartItem.Part.WEAPON_HANDLE
                || part.part() == DungeonsCombatPartItem.Part.PICKAXE_HANDLE) {
                if (!handle.isEmpty()) return null;
                handle = stack;
            } else {
                return null;
            }
        }

        if (workingPart.isEmpty() || handle.isEmpty()) return null;
        DungeonsCombatPartItem.Part workingType =
            ((DungeonsCombatPartItem) workingPart.getItem()).part();
        DungeonsCombatPartItem.Part handleType =
            ((DungeonsCombatPartItem) handle.getItem()).part();
        boolean workingPickaxe = workingType == DungeonsCombatPartItem.Part.PICKAXE_HEAD;
        boolean handlePickaxe = handleType == DungeonsCombatPartItem.Part.PICKAXE_HANDLE;
        if (!(workingPickaxe || workingType == DungeonsCombatPartItem.Part.BLADE)
            || !(handlePickaxe || handleType == DungeonsCombatPartItem.Part.WEAPON_HANDLE)
            || !DungeonsCombatAssemblyRules.isMatchingPair(
                workingPickaxe, handlePickaxe,
                DungeonsCombatPartItem.getTarget(workingPart),
                DungeonsCombatPartItem.getTarget(handle))) return null;
        boolean pickaxePair = workingPickaxe && handlePickaxe;

        if (DungeonsCombatPartItem.getMaterial(workingPart).isBlank()
            || !handle.hasTag()
            || handle.getTag().getString(DungeonsCombatPartItem.HANDLE_MATERIAL_TAG).isBlank()) {
            return null;
        }

        ResourceLocation targetId = ResourceLocation.tryParse(
            DungeonsCombatPartItem.getTarget(workingPart));
        String profileId = ((DungeonsCombatPartItem) handle.getItem()).handleProfileId();
        if (targetId == null
            || !DungeonsCombatForgingEvents.isValidTarget(targetId, pickaxePair)
            || (!pickaxePair && !DungeonsCombatHandleRules.matchesHandleProfile(
                targetId.toString(), profileId))) return null;

        return new Inputs(workingPart, handle);
    }

    private record Inputs(ItemStack workingPart, ItemStack handle) {}
}
