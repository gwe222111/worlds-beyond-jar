package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyond;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hides the vanilla active-potion display without removing or weakening any status effects. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT)
public final class StatusEffectOverlayHandler {
    private StatusEffectOverlayHandler() {}

    @SubscribeEvent
    public static void hidePotionEffectIcons(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() == VanillaGuiOverlay.POTION_ICONS.type()) {
            event.setCanceled(true);
        }
    }
}
