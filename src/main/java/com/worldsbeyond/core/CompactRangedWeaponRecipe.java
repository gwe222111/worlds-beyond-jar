package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.level.Level;

/**
 * Marks a supported vanilla or Eternal Tales bow/crossbow stack as compact without replacing its
 * item type. Its original registry ID, model overrides, durability, enchantments
 * and mod-owned NBT are therefore preserved.
 *
 * Ingredients: one supported bow/crossbow, one leather, one string and
 * one iron nugget.
 */
public final class CompactRangedWeaponRecipe extends CustomRecipe {
    public CompactRangedWeaponRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        return findSource(inventory) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        ItemStack source = findSource(inventory);
        return source.isEmpty() ? ItemStack.EMPTY
            : CompactRangedWeaponProfile.createCompactCopy(source).copyWithCount(1);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inventory) {
        return NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 4;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        // Output is stack-dependent and is assembled from the exact input weapon.
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorldsBeyondRecipes.COMPACT_RANGED_CONVERSION.get();
    }

    private static ItemStack findSource(CraftingContainer inventory) {
        ItemStack source = ItemStack.EMPTY;
        boolean leather = false;
        boolean string = false;
        boolean ironNugget = false;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;

            if (CompactRangedCuriosCompat.isSupportedRangedWeapon(stack.getItem())
                && !CompactRangedWeaponProfile.isCompact(stack)) {
                if (!source.isEmpty() || stack.getCount() != 1) return ItemStack.EMPTY;
                source = stack;
            } else if (stack.is(Items.LEATHER)) {
                if (leather || stack.getCount() != 1) return ItemStack.EMPTY;
                leather = true;
            } else if (stack.is(Items.STRING)) {
                if (string || stack.getCount() != 1) return ItemStack.EMPTY;
                string = true;
            } else if (stack.is(Items.IRON_NUGGET)) {
                if (ironNugget || stack.getCount() != 1) return ItemStack.EMPTY;
                ironNugget = true;
            } else {
                return ItemStack.EMPTY;
            }
        }

        return !source.isEmpty() && leather && string && ironNugget
            ? source : ItemStack.EMPTY;
    }
}
