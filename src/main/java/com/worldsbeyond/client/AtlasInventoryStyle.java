package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyond;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Replaces only the player's standard inventory screen; container screens are untouched. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AtlasInventoryStyle {
    private AtlasInventoryStyle() {}

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() == null
            || event.getNewScreen().getClass() != InventoryScreen.class) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        event.setNewScreen(new ExplorerInventoryScreen(minecraft.player));
    }
}
