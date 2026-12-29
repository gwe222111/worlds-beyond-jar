package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Client-only tooltip hints for the optional Cold Sweat cloak bonuses. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT)
public final class CloakTooltipCompat {
    private CloakTooltipCompat() {}

    @SubscribeEvent
    public static void addThermalProfile(ItemTooltipEvent event) {
        if (!ModList.get().isLoaded("cold_sweat")) return;

        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (itemId == null || !"capesandcloaks".equals(itemId.getNamespace())) return;

        CloakThermalProfile.Resistance resistance =
            CloakThermalProfile.forRegistryPath(itemId.getPath());
        if (resistance == null) return;

        event.getToolTip().add(Component.translatable(
            "tooltip.worldsbeyond.cloak_cold_resistance",
            Math.round(resistance.cold() * 100.0D)).withStyle(ChatFormatting.AQUA));
        event.getToolTip().add(Component.translatable(
            "tooltip.worldsbeyond.cloak_heat_resistance",
            Math.round(resistance.heat() * 100.0D)).withStyle(ChatFormatting.GOLD));

        if (CloakWardrobeService.isAppearanceOnly(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_appearance_only")
                .withStyle(ChatFormatting.GRAY));
        }

        CloakLiningItem.Tier lining = CloakLiningData.tier(event.getItemStack());
        if (lining != null) {
            event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.lining.applied",
                Component.translatable("item.worldsbeyond." + lining.itemId()),
                Math.round(CloakLiningData.quality(event.getItemStack()) * 100.0F))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
