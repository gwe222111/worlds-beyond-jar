package com.worldsbeyond.core;

import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class VillagerTradeHandler {
    private VillagerTradeHandler() {}

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        event.getTrades().values().forEach(java.util.List::clear);
    }

    @SubscribeEvent
    public static void onWanderingTraderTrades(WandererTradesEvent event) {
        event.getGenericTrades().clear();
        event.getRareTrades().clear();
    }
}
