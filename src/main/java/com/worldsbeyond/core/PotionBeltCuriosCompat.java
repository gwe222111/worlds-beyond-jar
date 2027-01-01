package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import top.theillusivec4.curios.api.CuriosApi;

/** Curios validator for the independent quick-potion belt slot. */
public final class PotionBeltCuriosCompat {
    public static final String SLOT_ID = "worldsbeyond_potion_belt";
    private static final ResourceLocation VALIDATOR_ID =
        ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID, "potion_belt");

    private PotionBeltCuriosCompat() {}

    public static void registerValidator() {
        CuriosApi.registerCurioPredicate(VALIDATOR_ID,
            slotResult -> !slotResult.stack().isEmpty()
                && slotResult.stack().getItem() instanceof PotionBeltItem);
    }
}
