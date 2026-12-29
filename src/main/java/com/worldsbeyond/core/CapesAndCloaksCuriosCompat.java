package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Optional Capes & Cloaks integration.
 *
 * The validator identifies cloak and mantle items by their registry namespace,
 * so new cloaks added by Capes & Cloaks do not need to be hard-coded here.
 */
public final class CapesAndCloaksCuriosCompat {
    public static final String SLOT_ID = "worldsbeyond_cloak";
    private static final ResourceLocation VALIDATOR_ID =
        new ResourceLocation(WorldsBeyond.MOD_ID, "capes_and_cloaks");

    private CapesAndCloaksCuriosCompat() {}

    /** Must be called during mod construction, before Curios loads slot datapacks. */
    public static void registerValidator() {
        CuriosApi.registerPredicate(VALIDATOR_ID,
            slotResult -> isCloak(slotResult.stack()));
    }

    public static boolean isCloak(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !"capesandcloaks".equals(id.getNamespace())) return false;

        String path = id.getPath();
        // Gliding cloaks must remain in the chest slot: Capes & Cloaks only
        // enables elytra-style flight there, not from Curios.
        if (path.contains("gliding")) return false;
        return path.contains("cloak") || path.contains("mantle");
    }
}
