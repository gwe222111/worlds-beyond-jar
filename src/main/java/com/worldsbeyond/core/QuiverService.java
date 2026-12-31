package com.worldsbeyond.core;

import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

/**
 * Supplies a bow with one stored quiver arrow when the normal inventory has no
 * projectile. It transfers the arrow to inventory first, leaving Minecraft's
 * regular bow logic responsible for firing and consuming it.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class QuiverService {
    private QuiverService() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onArrowLoose(ArrowLooseEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
            || player.level().isClientSide() || event.isCanceled()) return;

        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return;

        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof QuiverItem);
        if (found.isEmpty()) return;

        SlotResult result = found.get();
        SlotContext context = result.slotContext();
        ItemStack updatedQuiver = result.stack().copy();
        ItemStack arrow = QuiverItem.takeOne(updatedQuiver);
        if (arrow.isEmpty()) return;

        // A one-item insertion is atomic: if inventory space is unavailable,
        // keep the original Curios stack untouched and do not lose ammunition.
        ItemStack incoming = arrow.copy();
        player.getInventory().add(incoming);
        if (!incoming.isEmpty()) return;

        handler.setEquippedCurio(context.identifier(), context.index(), updatedQuiver);
    }
}
