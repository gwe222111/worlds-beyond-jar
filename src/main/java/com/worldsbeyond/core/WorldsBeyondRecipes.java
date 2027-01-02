package com.worldsbeyond.core;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Custom dynamic crafting serializers used by the cloak sewing workflow. */
public final class WorldsBeyondRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, WorldsBeyond.MOD_ID);

    public static final RegistryObject<RecipeSerializer<?>> CLOAK_LINING_APPLICATION =
        SERIALIZERS.register("cloak_lining_application",
            () -> new SimpleCraftingRecipeSerializer<>(CloakLiningApplicationRecipe::new));
    public static final RegistryObject<RecipeSerializer<?>> CLOAK_LINING_REMOVAL =
        SERIALIZERS.register("cloak_lining_removal",
            () -> new SimpleCraftingRecipeSerializer<>(CloakLiningRemovalRecipe::new));
    public static final RegistryObject<RecipeSerializer<?>> CLOAK_THERMAL_LINING =
        SERIALIZERS.register("cloak_thermal_lining",
            () -> new SimpleCraftingRecipeSerializer<>(CloakThermalLiningRecipe::new));

    public static final RegistryObject<RecipeSerializer<?>> DUNGEONS_COMBAT_ASSEMBLY =
        SERIALIZERS.register("dungeons_combat_assembly",
            () -> new SimpleCraftingRecipeSerializer<>(DungeonsCombatAssemblyRecipe::new));
    public static final RegistryObject<RecipeSerializer<?>> DUNGEONS_COMBAT_GRIP_TEMPLATE =
        SERIALIZERS.register("dungeons_combat_grip_template",
            () -> new SimpleCraftingRecipeSerializer<>(DungeonsCombatGripTemplateRecipe::new));

    public static final RegistryObject<RecipeSerializer<?>> SHEATH_FABRIC_REPLACEMENT =
        SERIALIZERS.register("sheath_fabric_replacement",
            () -> new SimpleCraftingRecipeSerializer<>(SheathFabricReplacementRecipe::new));

    public static final RegistryObject<RecipeSerializer<?>> WEAPON_SHEATH_CRAFTING =
        SERIALIZERS.register("weapon_sheath_crafting",
            () -> new SimpleCraftingRecipeSerializer<>(WeaponSheathCraftingRecipe::new));

    public static final RegistryObject<RecipeSerializer<?>> SIMPLY_SWORD_PARTS =
        SERIALIZERS.register("simply_sword_parts",
            () -> new SimpleCraftingRecipeSerializer<>(SimplySwordPartsRecipe::new));



    private WorldsBeyondRecipes() {}

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }
}
