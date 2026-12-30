package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

/**
 * Creates a correctly fitted sheath from the actual weapon without consuming or
 * modifying it. The material is selected by the recipe id; its token is unique,
 * which prevents overlapping recipes for visually similar materials.
 */
public final class WeaponSheathCraftingRecipe extends CustomRecipe {
    private static final String RECIPE_PREFIX = "weapon_sheath_crafting_";
    private static final Map<String, String> MATERIAL_INGREDIENTS = Map.ofEntries(
        Map.entry("raw_hide", "minecraft:rabbit_hide"),
        Map.entry("leather", "minecraft:leather"),
        Map.entry("tanned_leather", "minecraft:leather_horse_armor"),
        Map.entry("studded_leather", "minecraft:iron_nugget"),
        Map.entry("wool", "minecraft:white_wool"),
        Map.entry("canvas", "minecraft:paper"),
        Map.entry("reinforced_canvas", "minecraft:flint"),
        Map.entry("copper", "minecraft:copper_ingot"),
        Map.entry("bronze", "minecraft:gold_nugget"),
        Map.entry("chainmail", "minecraft:chain"),
        Map.entry("iron", "minecraft:iron_ingot"),
        Map.entry("gold", "minecraft:gold_ingot"),
        Map.entry("silver", "minecraft:iron_horse_armor"),
        Map.entry("steel", "minecraft:netherite_scrap"),
        Map.entry("obsidian", "minecraft:obsidian"),
        Map.entry("amethyst", "minecraft:amethyst_shard"),
        Map.entry("prismarine", "minecraft:prismarine_shard"),
        Map.entry("scute", "minecraft:turtle_scute"),
        Map.entry("phantom", "minecraft:phantom_membrane"),
        Map.entry("quartz", "minecraft:quartz"),
        Map.entry("diamond", "minecraft:diamond"),
        Map.entry("netherite", "minecraft:netherite_ingot"),
        Map.entry("echo_crystal", "minecraft:echo_shard"),
        Map.entry("dragon_scale", "minecraft:dragon_breath"),
        Map.entry("et_pyronzyte", "eternal_tales:pyronzyte_ingot"),
        Map.entry("et_amber", "eternal_tales:amber"),
        Map.entry("et_ancienzyte", "eternal_tales:ancienzyte_ingot"),
        Map.entry("et_basalt_fiber", "eternal_tales:basalt_fiber"),
        Map.entry("dac_bronze", "dungeons_and_combat:bronze_ingot"),
        Map.entry("dac_cursed_silk", "dungeons_and_combat:cursed_silk"),
        Map.entry("dac_crimson", "dungeons_and_combat:crimson_ingot"),
        Map.entry("spell_fire", "minecraft:blaze_rod"),
        Map.entry("spell_ice", "irons_spellbooks:frozen_bone"),
        Map.entry("spell_lightning", "irons_spellbooks:lightning_bottle"),
        Map.entry("spell_holy", "irons_spellbooks:divine_pearl"),
        Map.entry("spell_ender", "minecraft:ender_pearl"),
        Map.entry("spell_blood", "irons_spellbooks:blood_vial"),
        Map.entry("spell_evocation", "minecraft:emerald"),
        Map.entry("spell_nature", "minecraft:poisonous_potato"),
        Map.entry("spell_eldritch", "minecraft:ghast_tear"),
        Map.entry("botania_manasteel", "botania:manasteel_ingot"),
        Map.entry("botania_terrasteel", "botania:terrasteel_ingot"),
        Map.entry("extrabotany_photonium", "extrabotany:photonium_ingot"),
        Map.entry("extrabotany_orichalcos", "extrabotany:orichalcos_ingot")
    );

    private final String materialId;

    public WeaponSheathCraftingRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
        String path = id.getPath();
        this.materialId = path.startsWith(RECIPE_PREFIX)
            ? path.substring(RECIPE_PREFIX.length()) : "";
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        return findInputs(inventory) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        Inputs inputs = findInputs(inventory);
        if (inputs == null) return ItemStack.EMPTY;

        ResourceLocation weaponId = ForgeRegistries.ITEMS.getKey(inputs.weapon().getItem());
        if (weaponId == null) return ItemStack.EMPTY;
        WeaponDurabilitySystem.WeaponType type = WeaponDurabilitySystem.typeFor(weaponId.toString());
        String sheathId = "weapon_sheath_" + type.id() + "_" + materialId;
        var sheathItem = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation(WorldsBeyond.MOD_ID, sheathId));
        return sheathItem == null ? ItemStack.EMPTY : new ItemStack(sheathItem);
    }

    /** Return the original weapon to the same grid slot; enchantments/NBT are untouched. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inventory) {
        NonNullList<ItemStack> remaining =
            NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        Inputs inputs = findInputs(inventory);
        if (inputs != null) {
            remaining.set(inputs.weaponSlot(), inputs.weapon().copyWithCount(1));
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 5;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorldsBeyondRecipes.WEAPON_SHEATH_CRAFTING.get();
    }

    private Inputs findInputs(CraftingContainer inventory) {
        String materialIngredientId = MATERIAL_INGREDIENTS.get(materialId);
        if (materialIngredientId == null) return null;
        var materialLocation = ResourceLocation.tryParse(materialIngredientId);
        var materialItem = materialLocation == null
            ? null : ForgeRegistries.ITEMS.getValue(materialLocation);
        if (materialItem == null) return null;

        ItemStack weapon = ItemStack.EMPTY;
        int weaponSlot = -1;
        boolean material = false;
        boolean fabric = false;
        boolean leather = false;
        boolean string = false;
        int used = 0;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            used++;

            if (WeaponSheathService.isWeapon(stack)) {
                if (!weapon.isEmpty()) return null;
                weapon = stack;
                weaponSlot = slot;
            } else if (stack.is(materialItem)) {
                if (material) return null;
                material = true;
            } else if (isWeaversCottonCloth(stack)) {
                if (fabric) return null;
                fabric = true;
            } else if (stack.is(Items.LEATHER)) {
                if (leather) return null;
                leather = true;
            } else if (stack.is(Items.STRING)) {
                if (string) return null;
                string = true;
            } else {
                return null;
            }
        }

        return used == 5 && !weapon.isEmpty() && material && fabric && leather && string
            ? new Inputs(weapon, weaponSlot) : null;
    }

    private static boolean isWeaversCottonCloth(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && "weaversparadise".equals(id.getNamespace())
            && "cotton_cloth".equals(id.getPath());
    }

    private record Inputs(ItemStack weapon, int weaponSlot) {}
}
