package com.worldsbeyond.core;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT)
public final class ClientKeyHandler {
    private static boolean compactRangedWasDown;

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

        if (minecraft.player == null || minecraft.getConnection() == null) {
            compactRangedWasDown = false;
            return;
        }

        boolean compactRangedDown = minecraft.screen == null
            && ClientKeyBindings.USE_COMPACT_RANGED.isDown();
        if (compactRangedDown != compactRangedWasDown) {
            WorldsBeyondNetwork.compactRangedInput(compactRangedDown);
            compactRangedWasDown = compactRangedDown;
        }
    }

    /**
     * Middle mouse is also Minecraft's vanilla pick-block binding. Cancel only
     * that action while a compact weapon is equipped; our separate KeyMapping
     * still receives the held state and sends its press/release packets.
     */
    @SubscribeEvent
    public static void suppressPickBlockForCompactWeapon(
        InputEvent.InteractionKeyMappingTriggered event
    ) {
        if (!event.isPickBlock()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen != null || minecraft.player == null) return;
        if (CompactRangedCuriosCompat.hasCompactRangedWeapon(minecraft.player)) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }
}
