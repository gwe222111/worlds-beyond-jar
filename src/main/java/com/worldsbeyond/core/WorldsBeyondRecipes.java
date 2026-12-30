package com.worldsbeyond.core;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Custom dynamic crafting serializers used by sewing and compact ranged-weapon conversion. */
public final class WorldsBeyondRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, WorldsBeyond.MOD_ID);

    public static final RegistryObject<RecipeSerializer<?>> CLOAK_LINING_APPLICATION =
        SERIALIZERS.register("cloak_lining_application",
            () -> new SimpleCraftingRecipeSerializer<>(CloakLiningApplicationRecipe::new));
    public static final RegistryObject<RecipeSerializer<?>> CLOAK_LINING_REMOVAL =
        SERIALIZERS.register("cloak_lining_removal",
            () -> new SimpleCraftingRecipeSerializer<>(CloakLiningRemovalRecipe::new));
    public static final RegistryObject<RecipeSerializer<?>> COMPACT_RANGED_CONVERSION =
        SERIALIZERS.register("compact_ranged_conversion",
            () -> new SimpleCraftingRecipeSerializer<>(CompactRangedWeaponRecipe::new));

    private WorldsBeyondRecipes() {}

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }
}
