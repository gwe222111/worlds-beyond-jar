package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public final class DungeonsCombatForgingRecipe extends CustomRecipe {
    private static final String HAMMER_ID = "dungeons_and_combat:blacksmith_hammer";

    public DungeonsCombatForgingRecipe(ResourceLocation id, CraftingBookCategory category) {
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

        ItemStack result;
        Item templateItem = inputs.template().getItem();
        if (templateItem == WorldsBeyondItems.DUNGEONS_COMBAT_BLADE_TEMPLATE.get()) {
            result = new ItemStack(WorldsBeyondItems.DUNGEONS_COMBAT_BLADE.get());
        } else if (templateItem == WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_TEMPLATE.get()) {
            result = new ItemStack(WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_HEAD.get());
        } else {
            result = new ItemStack(WorldsBeyondItems.DUNGEONS_COMBAT_WORKING_PART.get());
        }

        HeatedMetalIngotItem heated = (HeatedMetalIngotItem) inputs.heatedIngot().getItem();
        DungeonsCombatPartItem.setMaterial(result, heated.sourceMaterialId());
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inventory) {
        NonNullList<ItemStack> remaining =
            NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        Inputs inputs = findInputs(inventory);
        if (inputs == null) return remaining;

        remaining.set(inputs.hammerSlot(), inputs.hammer().copy());
        remaining.set(inputs.templateSlot(), inputs.template().copy());
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 3;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return new ItemStack(WorldsBeyondItems.DUNGEONS_COMBAT_BLADE.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorldsBeyondRecipes.DUNGEONS_COMBAT_FORGING.get();
    }

    private Inputs findInputs(CraftingContainer inventory) {
        if (!net.minecraftforge.fml.ModList.get().isLoaded("dungeons_and_combat")) return null;

        ItemStack heated = ItemStack.EMPTY;
        ItemStack hammer = ItemStack.EMPTY;
        ItemStack template = ItemStack.EMPTY;
        int hammerSlot = -1;
        int templateSlot = -1;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            if (!(stack.getItem() instanceof HeatedMetalIngotItem) && stack.getCount() != 1) return null;

            if (stack.getItem() instanceof HeatedMetalIngotItem) {
                if (!heated.isEmpty()) return null;
                heated = stack;
            } else if (isHammer(stack)) {
                if (!hammer.isEmpty()) return null;
                hammer = stack;
                hammerSlot = slot;
            } else if (isTemplate(stack)) {
                if (!template.isEmpty()) return null;
                template = stack;
                templateSlot = slot;
            } else {
                return null;
            }
        }

        if (heated.isEmpty() || hammer.isEmpty() || template.isEmpty()) return null;
        return new Inputs(heated, hammer, template, hammerSlot, templateSlot);
    }

    private static boolean isHammer(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && HAMMER_ID.equals(id.toString());
    }

    private static boolean isTemplate(ItemStack stack) {
        return stack.is(WorldsBeyondItems.DUNGEONS_COMBAT_BLADE_TEMPLATE.get())
            || stack.is(WorldsBeyondItems.DUNGEONS_COMBAT_WORKING_PART_TEMPLATE.get())
            || stack.is(WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_TEMPLATE.get());
    }

    private record Inputs(ItemStack heatedIngot, ItemStack hammer, ItemStack template,
                          int hammerSlot, int templateSlot) {}
}
