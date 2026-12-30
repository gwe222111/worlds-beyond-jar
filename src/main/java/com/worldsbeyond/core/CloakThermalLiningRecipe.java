package com.worldsbeyond.core;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/** Expensive thermal-lining recipes; these are valid only in the sewing-station menu. */
public final class CloakThermalLiningRecipe extends CustomRecipe {
    private static final String SILK_CLOTH = "weaversparadise:silk_cloth";
    private static final String SILK_CLOTH_BLOCK = "weaversparadise:silk_cloth_block";

    public CloakThermalLiningRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private CloakThermalLiningItem.Mode mode() {
        return CloakThermalLiningItem.Mode.byId(getId().getPath());
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        if (!isSewingStation(inventory)) return false;
        CloakThermalLiningItem.Mode mode = mode();
        if (mode == null) return false;

        Map<String, Integer> actual = new HashMap<>();
        int silkClothCount = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key == null) return false;
            String id = key.toString();
            if (SILK_CLOTH.equals(id) || SILK_CLOTH_BLOCK.equals(id)) {
                silkClothCount += stack.getCount();
            } else {
                actual.merge(id, stack.getCount(), Integer::sum);
            }
        }
        return silkClothCount == 1 && actual.equals(ingredientsFor(mode));
    }

    @Override
    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        if (!isSewingStation(inventory)) return ItemStack.EMPTY;
        CloakThermalLiningItem.Mode mode = mode();
        return mode == null || !matches(inventory, null)
            ? ItemStack.EMPTY : new ItemStack(WorldsBeyondItems.thermalLining(mode));
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        CloakThermalLiningItem.Mode mode = mode();
        return mode == null ? ItemStack.EMPTY : new ItemStack(WorldsBeyondItems.thermalLining(mode));
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorldsBeyondRecipes.CLOAK_THERMAL_LINING.get();
    }

    /**
     * Forge 1.20.1 exposes the parent menu through TransientCraftingContainer's
     * private field, not through the CraftingContainer interface. Resolve that
     * field by type (not its obfuscated name) and fail closed if unavailable.
     */
    private static boolean isSewingStation(CraftingContainer inventory) {
        for (Class<?> type = inventory.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!AbstractContainerMenu.class.isAssignableFrom(field.getType())) continue;
                try {
                    if (!field.trySetAccessible()) return false;
                    return field.get(inventory) instanceof CloakSewingMenu;
                } catch (IllegalAccessException | SecurityException exception) {
                    return false;
                }
            }
        }
        return false;
    }

    private static Map<String, Integer> ingredientsFor(CloakThermalLiningItem.Mode mode) {
        Map<String, Integer> ingredients = new HashMap<>();
        switch (mode) {
            case WARMING -> {
                ingredients.put("minecraft:netherite_ingot", 1);
                ingredients.put("minecraft:magma_cream", 2);
                ingredients.put("minecraft:blaze_powder", 2);
                ingredients.put("minecraft:blaze_rod", 1);
                ingredients.put("minecraft:fire_charge", 1);
                ingredients.put("minecraft:ghast_tear", 1);
            }
            case COOLING -> {
                ingredients.put("minecraft:heart_of_the_sea", 1);
                ingredients.put("minecraft:blue_ice", 2);
                ingredients.put("minecraft:prismarine_crystals", 2);
                ingredients.put("minecraft:diamond", 1);
                ingredients.put("minecraft:nautilus_shell", 1);
                ingredients.put("minecraft:packed_ice", 1);
            }
            case COMBINED -> {
                ingredients.put("worldsbeyond:warming_cloak_lining", 1);
                ingredients.put("worldsbeyond:cooling_cloak_lining", 1);
                ingredients.put("minecraft:nether_star", 1);
                ingredients.put("minecraft:echo_shard", 2);
                ingredients.put("minecraft:netherite_ingot", 1);
                ingredients.put("minecraft:heart_of_the_sea", 1);
            }
        }
        return ingredients;
    }
}
