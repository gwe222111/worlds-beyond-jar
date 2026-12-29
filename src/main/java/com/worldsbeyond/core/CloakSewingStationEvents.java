package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Adds a sewing mode to the actual Weavers Paradise Clothcrafting Station.
 * Normal right-click is untouched and still opens the fabric-quality minigame.
 * Sneak-right-click opens the vanilla 3x3 crafting screen at that same station.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CloakSewingStationEvents {
    private static final ResourceLocation WEAVERS_CLOTHCRAFTING_STATION =
        new ResourceLocation("weaversparadise", "clothcrafting_station");

    private CloakSewingStationEvents() {}

    @SubscribeEvent
    public static void onSneakRightClickStation(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getEntity().isShiftKeyDown()) return;
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(
            event.getLevel().getBlockState(event.getPos()).getBlock());
        if (!WEAVERS_CLOTHCRAFTING_STATION.equals(blockId)) return;

        // Cancel the mod's normal block interaction only for the sewing gesture.
        event.setCanceled(true);
        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);

        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        BlockPos stationPos = event.getPos();
        player.openMenu(new SimpleMenuProvider(
            (containerId, inventory, user) -> new CloakSewingMenu(containerId, inventory,
                ContainerLevelAccess.create(event.getLevel(), stationPos),
                ForgeRegistries.BLOCKS.getValue(WEAVERS_CLOTHCRAFTING_STATION)),
            Component.translatable("screen.worldsbeyond.cloak_sewing")));
    }
}
