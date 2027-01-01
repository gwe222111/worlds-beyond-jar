package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyond;
import com.worldsbeyond.core.WorldsBeyondItems;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

/** Registers the material-aware sheath display on the player's body. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WeaponSheathClientEvents {
    private static final WeaponSheathRenderer BODY_RENDERER = new WeaponSheathRenderer();
    // Experimental body display stays available for local testing, but is off in normal gameplay.
    private static final boolean ENABLE_BACK_DISPLAY_FOR_TESTING = false;

    private WeaponSheathClientEvents() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (!ENABLE_BACK_DISPLAY_FOR_TESTING) return;
        event.enqueueWork(() -> {
            WorldsBeyondItems.WEAPON_SHEATHS.values().forEach(
                sheath -> CuriosRendererRegistry.register(sheath.get(), () -> BACK_RENDERER));
            CuriosRendererRegistry.register(
                WorldsBeyondItems.PAPER_WEAPON_SHEATH.get(), () -> BACK_RENDERER);
        });
    }
}
