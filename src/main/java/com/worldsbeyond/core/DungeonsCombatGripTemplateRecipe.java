package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/** Infuses a blank weapon-handle pattern with one optional-mod magical material. */
public final class DungeonsCombatGripTemplateRecipe extends CustomRecipe {
    public DungeonsCombatGripTemplateRecipe(ResourceLocation id, CraftingBookCategory category) {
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

        ItemStack result = new ItemStack(WorldsBeyondItems.DUNGEONS_COMBAT_WEAPON_HANDLE_TEMPLATE.get());
        result.getOrCreateTag().putString(DungeonsCombatGripTemplateItem.GRIP_ID_TAG, inputs.grip().id());
        result.getOrCreateTag().putString(DungeonsCombatGripTemplateItem.GRIP_SOURCE_TAG,
            inputs.grip().sourceItemId());
        result.getOrCreateTag().putString(DungeonsCombatGripTemplateItem.GRIP_ELEMENT_TAG,
            inputs.grip().element());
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
        return WorldsBeyondRecipes.DUNGEONS_COMBAT_GRIP_TEMPLATE.get();
    }

    private Inputs findInputs(CraftingContainer inventory) {
        ItemStack blankTemplate = ItemStack.EMPTY;
        DungeonsCombatHandleRules.GripSpec grip = null;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            if (stack.getCount() != 1) return null;

            if (stack.is(WorldsBeyondItems.DUNGEONS_COMBAT_WEAPON_HANDLE_TEMPLATE.get())) {
                if (!blankTemplate.isEmpty() || DungeonsCombatGripTemplateItem.gripSpec(stack) != null) {
                    return null;
                }
                blankTemplate = stack;
                continue;
            }

            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (itemId == null || grip != null) return null;
            grip = DungeonsCombatHandleRules.bySourceItem(itemId.toString());
            if (grip == null || !ModList.get().isLoaded(grip.requiredMod())) return null;
        }

        return blankTemplate.isEmpty() || grip == null ? null : new Inputs(blankTemplate, grip);
    }

    private record Inputs(ItemStack template, DungeonsCombatHandleRules.GripSpec grip) {}
}
