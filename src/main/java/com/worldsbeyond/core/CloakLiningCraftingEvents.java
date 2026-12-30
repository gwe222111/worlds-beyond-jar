package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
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

    /** Notify the player when the station's dynamic recipe attaches a lining to a cloak. */
    @SubscribeEvent
    public static void onLiningApplied(PlayerEvent.ItemCraftedEvent event) {
        ItemStack result = event.getCrafting();
        if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(result)
            || !result.hasTag() || !result.getTag().contains(CloakLiningItem.NBT_KEY, 10)) return;

        CompoundTag data = result.getTag().getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier tier = CloakLiningData.tierFromData(data);
        if (tier == null) return;
        float quality = data.getFloat("Quality");
        event.getEntity().displayClientMessage(Component.translatable("message.worldsbeyond.lining.applied",
            Component.translatable("item.worldsbeyond." + tier.itemId()),
            Math.round(quality * 100.0F),
            Component.translatable(CloakLiningQuality.gradeKey(quality)))
            .withStyle(ChatFormatting.GREEN), true);
    }

    /** Notify the player when a permanent thermal source is sewn into a cloak. */
    @SubscribeEvent
    public static void onThermalLiningApplied(PlayerEvent.ItemCraftedEvent event) {
        ItemStack result = event.getCrafting();
        if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(result)) return;
        CloakThermalLiningItem.Mode mode = CloakThermalLiningData.mode(result);
        if (mode == null) return;
        event.getEntity().displayClientMessage(Component.translatable(
            "message.worldsbeyond.thermal_lining.applied",
            Component.translatable(mode.itemNameKey())).withStyle(ChatFormatting.GREEN), true);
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
