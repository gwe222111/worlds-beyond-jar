package com.worldsbeyond.core;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Reversible sewing operation: returns the same cloak without its lining,
 * puts the recovered lining into the consumed cloak's grid slot, and damages (but does not consume) the shears.
 */
public final class CloakLiningRemovalRecipe extends CustomRecipe {
    public CloakLiningRemovalRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer inventory, Level level) {
        return CloakSewingStationAccess.isSewingStation(inventory) && findInputs(inventory) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inventory, RegistryAccess registries) {
        if (!CloakSewingStationAccess.isSewingStation(inventory)) return ItemStack.EMPTY;
        Inputs inputs = findInputs(inventory);
        if (inputs == null) return ItemStack.EMPTY;

        ItemStack result = inputs.cloak().copyWithCount(1);
        if (CloakThermalLiningData.mode(result) != null) {
            CloakThermalLiningData.remove(result);
        } else {
            result.getOrCreateTag().remove(CloakLiningItem.NBT_KEY);
        }
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inventory) {
        NonNullList<ItemStack> remaining =
            NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
        Inputs inputs = findInputs(inventory);
        if (inputs == null) return remaining;

        CloakThermalLiningItem.Mode thermalMode = CloakThermalLiningData.mode(inputs.cloak());
        CompoundTag data = inputs.cloak().getTag().getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier tier = thermalMode == null ? CloakLiningData.tierFromData(data) : null;
        if (thermalMode == null && tier == null) return remaining;
        ItemStack usedShears = inputs.shears().copy();
        int nextDamage = usedShears.getDamageValue() + 1;
        if (nextDamage >= usedShears.getMaxDamage()) {
            usedShears = ItemStack.EMPTY;
        } else {
            usedShears.setDamageValue(nextDamage);
        }
        remaining.set(inputs.shearsSlot(), usedShears);

        if (thermalMode != null) {
            remaining.set(inputs.cloakSlot(), CloakThermalLiningData.createItem(thermalMode));
        } else {
            net.minecraft.world.item.Item recoveredItem = ForgeRegistries.ITEMS.getValue(
                new net.minecraft.resources.ResourceLocation(WorldsBeyond.MOD_ID, tier.itemId()));
            if (recoveredItem == null) return remaining;
            ItemStack recovered = new ItemStack(recoveredItem);
            if (!recovered.isEmpty()) {
                CloakLiningQuality.storeQuality(recovered, data.getFloat("Quality"),
                    data.getString("QualitySource"));
                remaining.set(inputs.cloakSlot(), recovered);
            }
        }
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
        return WorldsBeyondRecipes.CLOAK_LINING_REMOVAL.get();
    }

    private static Inputs findInputs(CraftingContainer inventory) {
        ItemStack cloak = ItemStack.EMPTY;
        ItemStack shears = ItemStack.EMPTY;
        int cloakSlot = -1;
        int shearsSlot = -1;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;

            if (CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(stack)
                && (CloakThermalLiningData.mode(stack) != null
                    || (stack.hasTag() && stack.getTag().contains(CloakLiningItem.NBT_KEY, 10)
                        && CloakLiningData.tier(stack) != null))) {
                if (!cloak.isEmpty()) return null;
                cloak = stack;
                cloakSlot = slot;
            } else if (stack.is(Items.SHEARS)) {
                if (!shears.isEmpty()) return null;
                shears = stack;
                shearsSlot = slot;
            } else {
                return null;
            }
        }

        return cloak.isEmpty() || shears.isEmpty()
            ? null : new Inputs(cloak, shears, cloakSlot, shearsSlot);
    }

    private record Inputs(ItemStack cloak, ItemStack shears, int cloakSlot, int shearsSlot) {}
}
