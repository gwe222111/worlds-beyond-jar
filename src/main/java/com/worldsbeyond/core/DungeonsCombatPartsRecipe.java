package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/** Reversible split/reassembly for every listed Dungeons & Combat weapon and pickaxe. */
public final class DungeonsCombatPartsRecipe extends CustomRecipe {
    private static final Set<String> PICKAXE_PATHS = Set.of(
        "blessed_gold_pickaxe", "copper_pickaxe", "crimson_pickaxe", "ebony_pickaxe",
        "molten_dark_steel_pickaxe", "sandstone_pickaxe", "silver_pickaxe",
        "steel_pickaxe", "titanium_pickaxe"
    );
    private static final Set<String> KNOWN_WEAPON_PATHS =
        Set.of("acid_molten_blazing_fists acid_molten_blazing_greathammer acid_molten_blazing_hammer acid_molten_blazing_sword bleesed_gold_axe blessed_gold_axe blessed_gold_axe_war blessed_gold_fist blessed_gold_sickle broken_sword bronze_dagger bronze_hammer bronze_sword bronze_war_hammer ceremonial_dagger cobalt_dagger cobalt_greataxe cobalt_long_sword copper_axe copper_axe_war copper_dagger copper_greathammer copper_hammer crimson_axe crimson_bloodweave_sword crimson_long_sword crimson_scythe crimson_sickle crimson_sickle_sword crimson_sovereign_sword cryolite_greatsword cryolite_lance cryolite_sickle cryolite_sword crystal_fists crystal_greatsword crystal_lance curse_molten_blazing_hammer cursed_molten_blazing_fist cursed_molten_blazing_greathammer cursed_molten_blazing_sword cursed_steel_dagger dagger dawn_breaker_sword delta_sword deserter_steel_sword diamond_lance diamond_sickle diamond_sword dragon_dagger_bone dragon_dagger_fire dragon_dagger_ice dragon_dagger_lightning dragon_greatsword_bone dragon_greatsword_fire dragon_greatsword_ice dragon_greatsword_lightning dragon_lance_bone dragon_lance_fire dragon_lance_ice dragon_lance_lightning dragon_sword_bone dragon_sword_fire dragon_sword_ice dragon_sword_lightning dragonsteel_fire_greatsword dragonsteel_fire_katana dragonsteel_fire_long_sword dragonsteel_fire_sickle dragonsteel_fire_sword dragonsteel_ice_greatsword dragonsteel_ice_katana dragonsteel_ice_long_sword dragonsteel_ice_sickle dragonsteel_ice_sword dragonsteel_lightning_greatsword dragonsteel_lightning_katana dragonsteel_lightning_long_sword dragonsteel_lightning_sickle dragonsteel_lightning_sword ebony_axe ebony_dagger ebony_long_sword ebony_scythe ebony_sickle elden_sensu_dagger executioner_axe fairy_scepter gold_lance golden_glaive golden_lance golden_lance_light golden_sickle heavy_hammer horde_torch_sword iron_axe iron_dagger iron_greataxe iron_mace iron_rapier long_katana long_sickle molten_blazing_fists molten_blazing_greathammer molten_blazing_hammer molten_blazing_lance molten_blazing_sword molten_bone_greatsword molten_bone_sword molten_cryolite_greatsword molten_cryolite_lance molten_cryolite_sickle molten_cryolite_sword molten_dark_steel_axe molten_dark_steel_axe_ii molten_dark_steel_dagger molten_dark_steel_greataxe molten_dark_steel_sword morning_star_mace neptunium_dagger neptunium_greathammer neptunium_hammer neptunium_trident netherite_dagger netherite_sword netherite_trident oath_sword old_axe pitchfork_lance pitchfork_spear pyromancer_scepter rotten_hammer royal_steel_sword sandstone_axe sandstone_axe_war sandstone_fist sandstone_sickle sandstorm_greatsword sandstorm_sword sanguine_scepter saw_cleaver_glaive saw_cleaver_sickle scepter_of_compensation silver_axe silver_dagger silver_lance silver_spear silver_sword slimy_knife steel_axe steel_axe_ii steel_dagger steel_greataxe steel_sword steel_tomahawk_axe steel_wolf_greatsword steel_wolf_sword stone_knife stone_lance stone_mace stone_spear sunrise_sickle sunrise_sword the_gravedigger_greataxe the_gravedigger_sword tin_dagger tin_greathammer tin_mace titanium_axe titanium_dragon_sword titanium_greatsword titanium_sickle titanium_sword true_sword wooden_battle_staff wooden_greathammer wooden_hammer wooden_knife wooden_mace wooden_staff wulfrum_greatsword wulfrum_katana wulfrum_rapier".split(" "));

    private final boolean disassembly;

    public DungeonsCombatPartsRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
        this.disassembly = id.getPath().endsWith("disassembly");
    }

    @Override public boolean matches(CraftingContainer inventory, Level level) {
        return findInputs(inventory) != null;
    }

    @Override public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        Inputs inputs = findInputs(inventory);
        if (inputs == null) return ItemStack.EMPTY;
        if (!disassembly) return DungeonsCombatPartItem.readOriginal(inputs.first());

        ItemStack result = new ItemStack(isPickaxe(inputs.first())
            ? WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_HEAD.get()
            : WorldsBeyondItems.DUNGEONS_COMBAT_WEAPON_PART.get());
        DungeonsCombatPartItem.storeOriginal(result, inputs.first());
        return result;
    }

    @Override public NonNullList<ItemStack> getRemainingItems(CraftingContainer inventory) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(
            inventory.getContainerSize(), ItemStack.EMPTY);
        if (!disassembly) return remaining;
        Inputs inputs = findInputs(inventory);
        if (inputs == null) return remaining;

        ItemStack handle = new ItemStack(isPickaxe(inputs.first())
            ? WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_HANDLE.get()
            : WorldsBeyondItems.DUNGEONS_COMBAT_WEAPON_HANDLE.get());
        DungeonsCombatPartItem.storeOriginal(handle, inputs.first());
        remaining.set(inputs.firstSlot(), handle);
        remaining.set(inputs.secondSlot(), inputs.second().copy());
        return remaining;
    }

    @Override public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }
    @Override public ItemStack getResultItem(RegistryAccess registries) {
        return ItemStack.EMPTY;
    }
    @Override public RecipeSerializer<?> getSerializer() {
        return WorldsBeyondRecipes.DUNGEONS_COMBAT_PARTS.get();
    }

    private Inputs findInputs(CraftingContainer inventory) {
        ItemStack first = ItemStack.EMPTY;
        ItemStack second = ItemStack.EMPTY;
        int firstSlot = -1;
        int secondSlot = -1;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            if (stack.getCount() != 1) return null;

            if (disassembly) {
                if (isDungeonsCombatEquipment(stack)) {
                    if (!first.isEmpty()) return null;
                    first = stack;
                    firstSlot = slot;
                } else if (stack.is(Items.SHEARS)) {
                    if (!second.isEmpty()) return null;
                    second = stack;
                    secondSlot = slot;
                } else return null;
            } else if (stack.getItem() instanceof DungeonsCombatPartItem part) {
                if (isWorkingPart(part.part())) {
                    if (!first.isEmpty()) return null;
                    first = stack;
                    firstSlot = slot;
                } else {
                    if (!second.isEmpty()) return null;
                    second = stack;
                    secondSlot = slot;
                }
            } else return null;
        }
        if (first.isEmpty() || second.isEmpty()) return null;
        if (disassembly) return new Inputs(first, firstSlot, second, secondSlot);

        DungeonsCombatPartItem.Part firstPart =
            ((DungeonsCombatPartItem) first.getItem()).part();
        DungeonsCombatPartItem.Part secondPart =
            ((DungeonsCombatPartItem) second.getItem()).part();
        boolean pickaxePair = firstPart == DungeonsCombatPartItem.Part.PICKAXE_HEAD
            && secondPart == DungeonsCombatPartItem.Part.PICKAXE_HANDLE;
        boolean weaponPair = firstPart == DungeonsCombatPartItem.Part.WEAPON_WORKING_PART
            && secondPart == DungeonsCombatPartItem.Part.WEAPON_HANDLE;
        if (!pickaxePair && !weaponPair) return null;

        CompoundTag firstData = DungeonsCombatPartItem.originalData(first);
        CompoundTag secondData = DungeonsCombatPartItem.originalData(second);
        if (firstData == null || secondData == null || !firstData.equals(secondData)) return null;
        return isDungeonsCombatEquipment(ItemStack.of(firstData.copy()))
            ? new Inputs(first, firstSlot, second, secondSlot) : null;
    }

    private static boolean isWorkingPart(DungeonsCombatPartItem.Part part) {
        return part == DungeonsCombatPartItem.Part.WEAPON_WORKING_PART
            || part == DungeonsCombatPartItem.Part.PICKAXE_HEAD;
    }
    private static boolean isPickaxe(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && "dungeons_and_combat".equals(id.getNamespace())
            && PICKAXE_PATHS.contains(id.getPath());
    }
    private static boolean isDungeonsCombatEquipment(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !"dungeons_and_combat".equals(id.getNamespace())) return false;
        String path = id.getPath();
        if (PICKAXE_PATHS.contains(path)) return true;
        if ("blacksmith_hammer".equals(path)) return false;
        return KNOWN_WEAPON_PATHS.contains(path)
            || !stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).isEmpty();
    }

    private record Inputs(ItemStack first, int firstSlot, ItemStack second, int secondSlot) {}
}
