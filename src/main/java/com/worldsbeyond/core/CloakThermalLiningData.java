package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Stores the independent permanent thermal-source lining without touching legacy fabric-lining NBT. */
public final class CloakThermalLiningData {
    public static final String NBT_KEY = "WorldsBeyondCloakThermalSource";

    private CloakThermalLiningData() {}

    public static CloakThermalLiningItem.Mode mode(ItemStack cloak) {
        if (cloak == null || cloak.isEmpty() || !cloak.hasTag()) return null;
        CompoundTag root = cloak.getTag();
        if (!root.contains(NBT_KEY, Tag.TAG_COMPOUND)) return null;
        CompoundTag data = root.getCompound(NBT_KEY);
        CloakThermalLiningItem.Mode mode = CloakThermalLiningItem.Mode.byId(data.getString("ModeId"));
        if (mode == null) mode = CloakThermalLiningItem.Mode.byId(data.getString("Item"));
        return mode;
    }

    public static void apply(ItemStack cloak, CloakThermalLiningItem.Mode mode) {
        if (cloak == null || cloak.isEmpty() || mode == null) return;
        CompoundTag data = new CompoundTag();
        data.putInt("SchemaVersion", 1);
        data.putString("ModeId", mode.id());
        data.putString("Item", mode.itemId());
        cloak.getOrCreateTag().put(NBT_KEY, data);
    }

    public static void remove(ItemStack cloak) {
        if (cloak != null && !cloak.isEmpty() && cloak.hasTag()) cloak.getTag().remove(NBT_KEY);
    }

    public static ItemStack createItem(CloakThermalLiningItem.Mode mode) {
        if (mode == null) return ItemStack.EMPTY;
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(WorldsBeyond.MOD_ID, mode.itemId()));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }
}
