package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Optional Capes & Cloaks integration.
 *
 * The Curios validator identifies ordinary cloak and mantle items by namespace
 * and item path, so newly added cloaks do not need to be hard-coded in a list.
 * Gliding variants are deliberately excluded from this Curios slot and are
 * recognized separately while equipped in the vanilla chest slot.
 */
public final class CapesAndCloaksCuriosCompat {
    public static final String SLOT_ID = "worldsbeyond_cloak";
    private static final String MOD_ID = "capesandcloaks";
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
        ResourceLocation id = getItemId(stack);
        return id != null && MOD_ID.equals(id.getNamespace())
            && CloakThermalProfile.isWearableCloakPath(id.getPath());
    }

    /**
     * Gliding cloaks must remain in EquipmentSlot.CHEST. This predicate lets
     * the thermal bridge recognize them without moving or wrapping the item.
     */
    public static boolean isGlidingCloak(ItemStack stack) {
        ResourceLocation id = getItemId(stack);
        return id != null && MOD_ID.equals(id.getNamespace())
            && CloakThermalProfile.isGlidingCloakPath(id.getPath());
    }

    private static ResourceLocation getItemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return ForgeRegistries.ITEMS.getKey(stack.getItem());
    }
}
