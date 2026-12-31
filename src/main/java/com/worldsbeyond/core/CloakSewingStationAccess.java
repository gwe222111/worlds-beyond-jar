package com.worldsbeyond.core;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;

import java.lang.reflect.Field;

/** Detects the custom sewing menu on Forge 1.20.1, whose crafting inventory does not expose its menu publicly. */
public final class CloakSewingStationAccess {
    private CloakSewingStationAccess() {}

    public static boolean isSewingStation(CraftingContainer inventory) {
        if (inventory == null) return false;
        for (Class<?> type = inventory.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!AbstractContainerMenu.class.isAssignableFrom(field.getType())) continue;
                try {
                    if (field.trySetAccessible()
                        && field.get(inventory) instanceof CloakSewingMenu) return true;
                } catch (IllegalAccessException | SecurityException ignored) {
                    // Fail closed: no normal crafting grid may use the sewing recipes.
                }
            }
        }
        return false;
    }
}
