package com.worldsbeyond.core;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingGetProjectileEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.LogicalSide;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

/**
 * Supplies a missing projectile from the independent quiver.
 * The server moves an arrow into an actual inventory stack before returning it,
 * so normal bow/crossbow logic consumes it and cancelled shots do not lose ammo.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class QuiverService {
    private QuiverService() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGetProjectile(LivingGetProjectileEvent event) {
        if (!(event.getEntity() instanceof Player player)
            || !event.getProjectileItemStack().isEmpty()) return;

        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return;

        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof QuiverItem);
        if (found.isEmpty()) return;

        SlotResult result = found.get();
        SlotContext context = result.slotContext();

        if (player.level().isClientSide) {
            // Predict the same arrow type on the client without changing persistent data.
            ItemStack preview = QuiverItem.peekOne(result.stack());
            if (!preview.isEmpty()) event.setProjectileItemStack(preview);
            return;
        }

        if (player.level().getServer() == null) return;
        ItemStack updatedQuiver = result.stack().copy();
        ItemStack inventoryArrow = QuiverItem.moveOneToInventory(player, updatedQuiver);
        if (inventoryArrow.isEmpty()) return;

        handler.setEquippedCurio(context.identifier(), context.index(), updatedQuiver);
        // This is the live inventory stack, not a detached copy; vanilla shrinks it on a shot.
        event.setProjectileItemStack(inventoryArrow);
    }
}
