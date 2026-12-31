package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

/** Client-side combat and optional Cold Sweat details for Capes & Cloaks items. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT)
public final class CloakTooltipCompat {
    private CloakTooltipCompat() {}

    @SubscribeEvent
    public static void addCloakStats(ItemTooltipEvent event) {
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (itemId == null || !"capesandcloaks".equals(itemId.getNamespace())) return;

        if (CloakWardrobeService.isAppearanceOnly(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_appearance_only")
                .withStyle(ChatFormatting.GRAY));
            return;
        }

        CloakThermalProfile.Resistance baseThermal =
            CloakThermalProfile.forRegistryPath(itemId.getPath());
        CloakCombatProfile.Stats baseCombat =
            CloakCombatProfile.forRegistryPath(itemId.getPath());
        if (baseThermal == null || baseCombat == null) return;

        CloakCombatProfile.Stats combat = CloakConditionData.applyCombat(
            CloakLiningData.withLining(baseCombat, event.getItemStack()), event.getItemStack());
        event.getToolTip().add(Component.translatable(
            "tooltip.worldsbeyond.cloak_attack_damage", decimal(combat.attackDamage()))
            .withStyle(ChatFormatting.RED));
        event.getToolTip().add(Component.translatable(
            "tooltip.worldsbeyond.cloak_armor", decimal(combat.armor()))
            .withStyle(ChatFormatting.BLUE));
        if (combat.armorToughness() > 0.0D) {
            event.getToolTip().add(Component.translatable(
                "tooltip.worldsbeyond.cloak_toughness", decimal(combat.armorToughness()))
                .withStyle(ChatFormatting.AQUA));
        }

        if (ModList.get().isLoaded("cold_sweat")) {
            CloakThermalProfile.Resistance thermal = CloakConditionData.applyThermal(
                CloakLiningData.withLining(baseThermal, event.getItemStack()),
                event.getItemStack(), itemId.getPath());
            event.getToolTip().add(Component.translatable(
                "tooltip.worldsbeyond.cloak_cold_resistance",
                Math.round(thermal.cold() * 100.0D)).withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable(
                "tooltip.worldsbeyond.cloak_heat_resistance",
                Math.round(thermal.heat() * 100.0D)).withStyle(ChatFormatting.GOLD));
        }

        CloakLiningItem.Tier lining = CloakLiningData.tier(event.getItemStack());
        if (lining != null) {
            float quality = CloakLiningData.quality(event.getItemStack());
            event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.lining.applied",
                Component.translatable("item.worldsbeyond." + lining.itemId()),
                Math.round(quality * 100.0F)).withStyle(ChatFormatting.LIGHT_PURPLE));
            event.getToolTip().add(Component.literal(CloakLiningQuality.starString(quality))
                .append(Component.literal("  "))
                .append(Component.translatable(CloakLiningQuality.gradeKey(quality)))
                .withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(Component.translatable(CloakLiningQuality.sourceKey(event.getItemStack()))
                .withStyle(ChatFormatting.DARK_GRAY));
        }

        CloakThermalLiningItem.Mode thermalMode = CloakThermalLiningData.mode(event.getItemStack());
        if (thermalMode != null) {
            event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.thermal_lining.applied",
                Component.translatable(thermalMode.itemNameKey()))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
            event.getToolTip().add(Component.translatable(thermalMode.effectKey())
                .withStyle(ChatFormatting.AQUA));
        }

        CloakConditionData.State condition = CloakConditionData.read(event.getItemStack());
        CloakConditionData.WeatherStats weather =
            CloakConditionData.weatherStats(itemId.getPath(), condition);
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_condition",
            condition.conditionPercent()).withStyle(condition.conditionPercent() <= 25
                ? ChatFormatting.RED : ChatFormatting.GREEN));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_wetness",
            condition.wetness()).withStyle(condition.wetness() >= 70
                ? ChatFormatting.BLUE : ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_dirt",
            condition.dirt()).withStyle(condition.dirt() >= 70
                ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_wind",
            weather.windProtection()).withStyle(ChatFormatting.AQUA));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_moisture",
            weather.moistureResistance()).withStyle(ChatFormatting.BLUE));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_breathability",
            weather.breathability()).withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_dirt_resistance",
            weather.dirtResistance()).withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_silence",
            weather.silence()).withStyle(ChatFormatting.DARK_AQUA));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_reinforcement",
            condition.reinforcement(), 3).withStyle(ChatFormatting.GOLD));
        event.getToolTip().add(Component.translatable("tooltip.worldsbeyond.cloak_waterproofing",
            condition.waterproofing(), 3).withStyle(ChatFormatting.GOLD));
        event.getToolTip().add(Component.translatable(condition.hoodRaised()
            ? "tooltip.worldsbeyond.cloak_hood_raised" : "tooltip.worldsbeyond.cloak_hood_lowered")
            .withStyle(ChatFormatting.GRAY));
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
