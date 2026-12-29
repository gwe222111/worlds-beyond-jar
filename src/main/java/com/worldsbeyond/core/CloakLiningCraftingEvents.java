package com.worldsbeyond.core;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Transfers Weavers Paradise fabric quality to the crafted lining. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CloakLiningCraftingEvents {
    private CloakLiningCraftingEvents() {}

    @SubscribeEvent
    public static void onLiningCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack result = event.getCrafting();
        if (result.isEmpty() || !(result.getItem() instanceof CloakLiningItem)) return;

        float quality = 0.0F;
        boolean found = false;
        for (int slot = 0; slot < event.getInventory().getContainerSize(); slot++) {
            ItemStack ingredient = event.getInventory().getItem(slot);
            java.util.OptionalDouble value = CloakLiningQuality.readFabricQuality(ingredient);
            if (value.isPresent()) {
                float normalized = (float) value.getAsDouble();
                quality = found ? Math.max(quality, normalized) : normalized;
                found = true;
            }
        }
        CloakLiningQuality.storeQuality(result, found ? quality : 0.65F);
    }
}
