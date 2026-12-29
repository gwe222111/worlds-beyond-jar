package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.OptionalDouble;

/** Transfers Weavers Paradise fabric quality to the crafted lining. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CloakLiningCraftingEvents {
    private static final float FALLBACK_QUALITY = 0.65F;

    private CloakLiningCraftingEvents() {}

    @SubscribeEvent
    public static void onLiningCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack result = event.getCrafting();
        if (result.isEmpty() || !(result.getItem() instanceof CloakLiningItem)) return;

        float bestQuality = 0.0F;
        boolean foundQuality = false;
        for (int slot = 0; slot < event.getInventory().getContainerSize(); slot++) {
            ItemStack ingredient = event.getInventory().getItem(slot);
            if (!isWeaversParadiseFabric(ingredient)) continue;

            OptionalDouble value = CloakLiningQuality.readFabricQuality(ingredient);
            if (value.isEmpty()) continue;

            bestQuality = foundQuality
                ? Math.max(bestQuality, (float) value.getAsDouble())
                : (float) value.getAsDouble();
            foundQuality = true;
        }

        CloakLiningQuality.storeQuality(result,
            foundQuality ? bestQuality : FALLBACK_QUALITY,
            foundQuality ? CloakLiningQuality.SOURCE_WEAVERS_PARADISE : CloakLiningQuality.SOURCE_FALLBACK);
    }

    /**
     * Accept actual Weavers Paradise fabric/capes and quality-bearing Capes & Cloaks
     * items. The source quality is read from the stack's NBT, never inferred from
     * the item name or unrelated ingredients.
     */
    private static boolean isWeaversParadiseFabric(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String path = id.getPath();
        if ("weaversparadise".equals(id.getNamespace())) {
            return path.endsWith("_cloth") || path.endsWith("_cloth_block") || path.endsWith("_cape");
        }
        return "capesandcloaks".equals(id.getNamespace())
            && CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(stack);
    }
}
