package com.worldsbeyond.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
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

        // Capes & Cloaks handles the actual 3D hood on H. Mirror that input to the
        // server-side condition NBT; Shift+H is reserved for its face-reveal action.
        if (ClientKeyBindings.TOGGLE_CLOAK_HOOD.consumeClick()
            && !Screen.hasShiftDown()
            && minecraft.screen == null
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            WorldsBeyondNetwork.requestCloakHoodToggle();
        }

        if (ClientKeyBindings.OPEN_CLOAK_WARDROBE.consumeClick()
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            WorldsBeyondNetwork.requestCloakWardrobe();
        }

        if (ClientKeyBindings.OPEN_POTION_BELT.consumeClick()
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            minecraft.getConnection().sendCommand("worldsbeyond potionbelt menu");
        }

        if (minecraft.screen == null && minecraft.player != null && minecraft.getConnection() != null) {
            for (int pocket = 0; pocket < ClientKeyBindings.USE_POTION_POCKETS.length; pocket++) {
                if (ClientKeyBindings.USE_POTION_POCKETS[pocket].consumeClick()) {
                    minecraft.getConnection().sendCommand("worldsbeyond potionbelt use " + (pocket + 1));
                }
            }
        }

        if (ClientKeyBindings.TOGGLE_WEAPON_SHEATH.consumeClick()
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            minecraft.getConnection().sendCommand("worldsbeyond weapon toggle");
        }
    }
}
