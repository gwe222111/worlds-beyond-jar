package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyond;
import com.worldsbeyond.core.WorldsBeyondMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Registers the sheath menu screen through the Forge 1.20.1 client lifecycle. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WeaponSheathScreenRegistration {
    private WeaponSheathScreenRegistration() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(WorldsBeyondMenus.WEAPON_SHEATH.get(), WeaponSheathScreen::new);
            MenuScreens.register(WorldsBeyondMenus.POTION_BELT.get(), PotionBeltScreen::new);
        });
    }
}
