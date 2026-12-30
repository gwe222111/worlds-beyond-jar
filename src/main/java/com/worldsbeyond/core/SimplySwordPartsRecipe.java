package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Reversible crafting for Simply Swords weapons.
 *
 * Recipe id "simply_sword_disassembly" turns a Simply Swords weapon and shears
 * into a blade (crafting result) plus a hilt (remaining item). Recipe id
 * "simply_sword_reassembly" restores the exact original stack from matching
 * parts. All checks use registry ids and vanilla weapon attributes only.
 */
public final class SimplySwordPartsRecipe extends CustomRecipe {
    private final boolean disassembly;

    public SimplySwordPartsRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
        this.disassembly = id.getPath().endsWith("disassembly");
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        return findInputs(inventory) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        Inputs inputs = findInputs(inventory);
        if (inputs == null) return ItemStack.EMPTY;

        if (disassembly) {
            ItemStack blade = new ItemStack(WorldsBeyondItems.SWORD_BLADE.get());
            SwordPartItem.storeOriginal(blade, inputs.first());
            return blade;
        }

        return SwordPartItem.readOriginal(inputs.first());
    }

    /**
     * The hilt occupies the original weapon's grid slot and the shears are
     * returned to their own slot. This gives two distinct output items without
     * dropping or cloning the source weapon.
     */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inventory) {
        NonNullList<ItemStack> remaining =
            NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        if (!disassembly) return remaining;

        Inputs inputs = findInputs(inventory);
        if (inputs == null) return remaining;

        ItemStack hilt = new ItemStack(WorldsBeyondItems.SWORD_HILT.get());
        SwordPartItem.storeOriginal(hilt, inputs.first());
        remaining.set(inputs.firstSlot(), hilt);
        remaining.set(inputs.secondSlot(), inputs.second().copy());
        return remaining;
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
        return WorldsBeyondRecipes.SIMPLY_SWORD_PARTS.get();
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
                if (isSimplySwordsWeapon(stack)) {
                    if (!first.isEmpty()) return null;
                    first = stack;
                    firstSlot = slot;
                } else if (stack.is(net.minecraft.world.item.Items.SHEARS)) {
                    if (!second.isEmpty()) return null;
                    second = stack;
                    secondSlot = slot;
                } else {
                    return null;
                }
            } else {
                if (stack.getItem() instanceof SwordPartItem bladePart
                    && bladePart.part() == SwordPartItem.Part.BLADE) {
                    if (!first.isEmpty()) return null;
                    first = stack;
                    firstSlot = slot;
                } else if (stack.getItem() instanceof SwordPartItem hiltPart
                    && hiltPart.part() == SwordPartItem.Part.HILT) {
                    if (!second.isEmpty()) return null;
                    second = stack;
                    secondSlot = slot;
                } else {
                    return null;
                }
            }
        }

        if (first.isEmpty() || second.isEmpty()) return null;
        if (disassembly) return new Inputs(first, firstSlot, second, secondSlot);

        CompoundTag bladeData = SwordPartItem.originalData(first);
        CompoundTag hiltData = SwordPartItem.originalData(second);
        if (bladeData == null || hiltData == null || !bladeData.equals(hiltData)) return null;

        ItemStack original = ItemStack.of(bladeData.copy());
        return isSimplySwordsWeapon(original)
            ? new Inputs(first, firstSlot, second, secondSlot) : null;
    }

    private static boolean isSimplySwordsWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && "simplyswords".equals(id.getNamespace())
            && WeaponSheathService.isWeapon(stack);
    }

    private record Inputs(ItemStack first, int firstSlot, ItemStack second, int secondSlot) {}
}
