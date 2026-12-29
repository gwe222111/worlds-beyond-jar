package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dynamic sewing operation: returns the exact Capes & Cloaks garment with its
 * original NBT intact and adds the selected lining as Worlds Beyond metadata.
 */
public final class CloakLiningApplicationRecipe extends CustomRecipe {
    public CloakLiningApplicationRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        Inputs inputs = findInputs(inventory);
        return inputs != null && canApply(inputs.cloak(), inputs.lining());
    }

    @Override
    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        Inputs inputs = findInputs(inventory);
        if (inputs == null || !canApply(inputs.cloak(), inputs.lining())) return ItemStack.EMPTY;

        ItemStack result = inputs.cloak().copyWithCount(1);
        CloakLiningItem.Tier tier = ((CloakLiningItem) inputs.lining().getItem()).tier();
        float quality = CloakLiningQuality.readStoredQuality(inputs.lining());

        CompoundTag liningData = new CompoundTag();
        liningData.putInt("SchemaVersion", 1);
        liningData.putInt("Tier", tier.ordinal()); // Legacy-compatible fallback.
        liningData.putString("TierId", tier.itemId()); // Stable identifier for future enum changes.
        liningData.putFloat("Quality", quality);
        liningData.putString("Item", tier.itemId());
        liningData.putString("QualitySource", CloakLiningQuality.source(inputs.lining()));
        result.getOrCreateTag().put(CloakLiningItem.NBT_KEY, liningData);
        return result;
    }

    /**
     * If a lined cloak is upgraded, return the previous lining intact in the
     * original cloak slot. This prevents losing its quality or valuable materials.
     */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inventory) {
        NonNullList<ItemStack> remaining =
            NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        Inputs inputs = findInputs(inventory);
        if (inputs == null || !inputs.cloak().hasTag()
            || !inputs.cloak().getTag().contains(CloakLiningItem.NBT_KEY, 10)) return remaining;

        CompoundTag oldData = inputs.cloak().getTag().getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier oldTier = CloakLiningData.tierFromData(oldData);
        if (oldTier == null) return remaining;

        Item oldItem = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation(WorldsBeyond.MOD_ID, oldTier.itemId()));
        if (oldItem == null) return remaining;

        ItemStack recovered = new ItemStack(oldItem);
        CloakLiningQuality.storeQuality(recovered, oldData.getFloat("Quality"),
            oldData.getString("QualitySource"));
        remaining.set(inputs.cloakSlot(), recovered);
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        // The output depends on the exact garment in the input grid.
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorldsBeyondRecipes.CLOAK_LINING_APPLICATION.get();
    }

    private static Inputs findInputs(CraftingContainer inventory) {
        ItemStack cloak = ItemStack.EMPTY;
        ItemStack lining = ItemStack.EMPTY;
        int cloakSlot = -1;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;

            if (CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(stack)) {
                if (!cloak.isEmpty()) return null;
                cloak = stack;
                cloakSlot = slot;
            } else if (stack.getItem() instanceof CloakLiningItem) {
                if (!lining.isEmpty()) return null;
                lining = stack;
            } else {
                return null;
            }
        }
        return cloak.isEmpty() || lining.isEmpty()
            ? null : new Inputs(cloak, lining, cloakSlot);
    }

    private static boolean canApply(ItemStack cloak, ItemStack lining) {
        if (cloak.isEmpty() || lining.isEmpty()
            || !(lining.getItem() instanceof CloakLiningItem liningItem)
            || !CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(cloak)) return false;

        if (!cloak.hasTag() || !cloak.getTag().contains(CloakLiningItem.NBT_KEY, 10)) return true;
        CompoundTag old = cloak.getTag().getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier oldTier = CloakLiningData.tierFromData(old);
        if (oldTier == null) return true;

        float oldQuality = old.getFloat("Quality");
        CloakLiningItem.Tier newTier = liningItem.tier();
        float newQuality = CloakLiningQuality.readStoredQuality(lining);
        return newTier.progressionRank() > oldTier.progressionRank()
            || (newTier == oldTier && newQuality > oldQuality + 0.0001F);
    }

    private record Inputs(ItemStack cloak, ItemStack lining, int cloakSlot) {}
}
