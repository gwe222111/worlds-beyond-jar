package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyond;
import com.worldsbeyond.core.WorldsBeyondItems;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

/** Registers the material-aware back display for all permanent and paper sheaths. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WeaponSheathClientEvents {
    private static final WeaponSheathRenderer BACK_RENDERER = new WeaponSheathRenderer();

    private WeaponSheathClientEvents() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            WorldsBeyondItems.WEAPON_SHEATHS.values().forEach(
                sheath -> CuriosRendererRegistry.register(sheath.get(), () -> BACK_RENDERER));
            CuriosRendererRegistry.register(
                WorldsBeyondItems.PAPER_WEAPON_SHEATH.get(), () -> BACK_RENDERER);
        });
    }
}
