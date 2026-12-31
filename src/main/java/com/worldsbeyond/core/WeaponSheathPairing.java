package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Registry-based rules for the compact two-weapon sheath harness. */
public final class WeaponSheathPairing {
    private WeaponSheathPairing() {}

    /** Daggers, knives/kunai and sais can use the second retention loop. */
    public static boolean isPairable(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !WeaponSheathService.isWeapon(stack)) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        WeaponDurabilitySystem.WeaponType type = WeaponDurabilitySystem.typeFor(id.toString());
        return type == WeaponDurabilitySystem.WeaponType.DAGGER
            || type == WeaponDurabilitySystem.WeaponType.KNIFE
            || type == WeaponDurabilitySystem.WeaponType.SAI;
    }

    public static boolean canStoreTogether(ItemStack first, ItemStack second) {
        return isPairable(first) && isPairable(second);
    }
}
