package com.worldsbeyond.core;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Replaces the dirty cloth insert in any material sheath without losing its contents. */
public final class SheathFabricReplacementRecipe extends CustomRecipe {
    public SheathFabricReplacementRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        return findSheath(inventory) != null && findWool(inventory) != null
            && countNonEmpty(inventory) == 2;
    }

    @Override
    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        ItemStack sheath = findSheath(inventory);
        if (sheath == null || findWool(inventory) == null || countNonEmpty(inventory) != 2) {
            return ItemStack.EMPTY;
        }
        ItemStack result = sheath.copyWithCount(1);
        WeaponSheathItem.setFabricDirt(result, 0);
        result.getOrCreateTag().remove(WeaponSheathItem.FABRIC_AGE_DAY_TAG);
        return result;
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
        return WorldsBeyondRecipes.SHEATH_FABRIC_REPLACEMENT.get();
    }

    private static ItemStack findSheath(CraftingContainer inventory) {
        ItemStack found = ItemStack.EMPTY;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof WeaponSheathItem)) continue;
            if (!found.isEmpty()) return null;
            found = stack;
        }
        return found.isEmpty() ? null : found;
    }

    private static ItemStack findWool(CraftingContainer inventory) {
        ItemStack found = ItemStack.EMPTY;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !stack.is(Items.WHITE_WOOL)) continue;
            if (!found.isEmpty()) return null;
            found = stack;
        }
        return found.isEmpty() ? null : found;
    }

    private static int countNonEmpty(CraftingContainer inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (!inventory.getItem(slot).isEmpty()) count++;
        }
        return count;
    }
}
