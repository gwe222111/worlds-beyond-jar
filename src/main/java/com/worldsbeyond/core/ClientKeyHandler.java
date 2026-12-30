package com.worldsbeyond.core;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT)
public final class ClientKeyHandler {
    private ClientKeyHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (ClientKeyBindings.SHOW_FLOOR.consumeClick()
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            minecraft.getConnection().sendCommand("worldsbeyond floor");
        }

        if (ClientKeyBindings.OPEN_WEAPON_SHEATH_MENU.consumeClick()
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            minecraft.getConnection().sendCommand("worldsbeyond weapon menu");
        }

        if (ClientKeyBindings.OPEN_CLOAK_WARDROBE.consumeClick()
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            WorldsBeyondNetwork.requestCloakWardrobe();
        }

        if (ClientKeyBindings.TOGGLE_WEAPON_SHEATH.consumeClick()
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            minecraft.getConnection().sendCommand("worldsbeyond weapon toggle");
        }
    }
}
