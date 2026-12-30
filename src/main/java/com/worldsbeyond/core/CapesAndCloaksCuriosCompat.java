package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.Set;

/**
 * Optional Capes & Cloaks integration.
 *
 * The Curios validator identifies ordinary cloak and mantle items by namespace
 * and item path, so newly added cloaks do not need to be hard-coded in a list.
 * Gliding variants stay in the chest slot; the thermal bridge also recognizes
 * ordinary cloak registry IDs there, so it does not depend on a special glider ID.
 */
public final class CapesAndCloaksCuriosCompat {
    public static final String SLOT_ID = "worldsbeyond_cloak";
    private static final Set<String> MOD_IDS = Set.of("capesandcloaks", "golgepelerini");
    private static final ResourceLocation VALIDATOR_ID =
        new ResourceLocation(WorldsBeyond.MOD_ID, "capes_and_cloaks");

    private CapesAndCloaksCuriosCompat() {}

    /** True for the current mod ID and the original ID used before Capes & Cloaks 1.0.0. */
    public static boolean isSupportedNamespace(String namespace) {
        return namespace != null && MOD_IDS.contains(namespace);
    }

    /** Whether either the current or legacy Capes & Cloaks mod ID is loaded. */
    public static boolean isModLoaded() {
        return MOD_IDS.stream().anyMatch(id -> ModList.get().isLoaded(id));
    }

    /** Register before server datapacks are loaded. */
    public static void registerValidator() {
        // Curios 5.8+ exposes this as registerCurioPredicate in the 1.20.1 API.
        CuriosApi.registerCurioPredicate(VALIDATOR_ID,
            slotResult -> isCloak(slotResult.stack()));
    }

    /** Ordinary cloaks and mantles eligible for the dedicated cosmetic Curios slot. */
    public static boolean isCloak(ItemStack stack) {
        ResourceLocation id = getItemId(stack);
        return id != null && isSupportedNamespace(id.getNamespace())
            && CloakThermalProfile.isWearableCloakPath(id.getPath());
    }

    /**
     * Any Capes & Cloaks cloak/mantle eligible for the shared thermal system.
     * This intentionally recognizes the original cloak registry ID too: a
     * gliding transformation may keep the base cloak ID and store its flight
     * state on the stack rather than register a second item.
     */
    public static boolean isCapesAndCloaksCloak(ItemStack stack) {
        ResourceLocation id = getItemId(stack);
        return id != null && isSupportedNamespace(id.getNamespace())
            && CloakThermalProfile.isThermalCloakPath(id.getPath());
    }

    /** Recognizes glider-specific registry paths when a version uses them. */
    public static boolean isGlidingCloak(ItemStack stack) {
        ResourceLocation id = getItemId(stack);
        return id != null && isSupportedNamespace(id.getNamespace())
            && CloakThermalProfile.isGlidingCloakPath(id.getPath());
    }

    private static ResourceLocation getItemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return ForgeRegistries.ITEMS.getKey(stack.getItem());
    }
}
