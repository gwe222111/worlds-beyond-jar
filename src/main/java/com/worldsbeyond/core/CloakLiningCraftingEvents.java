package com.worldsbeyond.core;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Transfers Weavers Paradise fabric quality to the crafted lining item. */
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
                double raw = value.getAsDouble();
                float normalized = (float) (raw > 1.0D ? raw / 100.0D : raw);
                normalized = Math.max(0.0F, Math.min(1.0F, normalized));
                quality = found ? Math.max(quality, normalized) : normalized;
                found = true;
            }
        }
        CloakLiningQuality.storeQuality(result, found ? quality : 0.65F);
    }
}
