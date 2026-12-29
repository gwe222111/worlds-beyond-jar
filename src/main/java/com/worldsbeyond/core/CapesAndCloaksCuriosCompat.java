package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Optional Capes & Cloaks integration.
 *
 * The validator identifies cloak and mantle items by namespace and item path,
 * so newly added cloaks do not need to be hard-coded in a registry list.
 */
public final class CapesAndCloaksCuriosCompat {
    public static final String SLOT_ID = "worldsbeyond_cloak";
    private static final ResourceLocation VALIDATOR_ID =
        new ResourceLocation(WorldsBeyond.MOD_ID, "capes_and_cloaks");

    private CapesAndCloaksCuriosCompat() {}

    /** Register before server datapacks are loaded. */
    public static void registerValidator() {
        // Curios 5.8+ exposes this as registerCurioPredicate in the 1.20.1 API.
        CuriosApi.registerCurioPredicate(VALIDATOR_ID,
            slotResult -> isCloak(slotResult.stack()));
    }

    public static boolean isCloak(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !"capesandcloaks".equals(id.getNamespace())) return false;
        return CloakThermalProfile.isWearableCloakPath(id.getPath());
    }
}
