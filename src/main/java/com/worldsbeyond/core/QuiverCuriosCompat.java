package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import top.theillusivec4.curios.api.CuriosApi;

/** Curios validator for the dedicated arrow-quiver equipment slot. */
public final class QuiverCuriosCompat {
    public static final String SLOT_ID = "worldsbeyond_quiver";
    private static final ResourceLocation VALIDATOR_ID =
        new ResourceLocation(WorldsBeyond.MOD_ID, "quiver");

    private QuiverCuriosCompat() {}

    public static void registerValidator() {
        CuriosApi.registerCurioPredicate(VALIDATOR_ID,
            slotResult -> !slotResult.stack().isEmpty()
                && slotResult.stack().getItem() instanceof QuiverItem);
    }
}
