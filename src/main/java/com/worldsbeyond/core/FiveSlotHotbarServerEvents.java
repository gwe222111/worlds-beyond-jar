package com.worldsbeyond.core;

import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * Keeps the authoritative selected slot inside the five active quick-access
 * cells, even if a client tries to select one of the four reserve slots.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class FiveSlotHotbarServerEvents {
    private FiveSlotHotbarServerEvents() {
    }

    @SubscribeEvent
    public static void clampServerSelectedSlot(TickEvent.PlayerTickEvent event) {
        if (event.side != LogicalSide.SERVER || event.phase != TickEvent.Phase.END
            || !(event.player instanceof ServerPlayer player)) {
            return;
        }

        int current = player.getInventory().selected;
        int allowed = FiveSlotHotbarRules.clampSelectedSlot(current);
        if (current != allowed) {
            player.getInventory().selected = allowed;
            player.connection.send(new ClientboundSetHeldSlotPacket(allowed));
        }
    }
}
