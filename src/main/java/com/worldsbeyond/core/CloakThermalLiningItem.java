package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;

import java.util.List;

/** A single-mode, permanent Cold Sweat thermal source sewn into a Capes & Cloaks garment. */
public final class CloakThermalLiningItem extends Item {
    private final Mode mode;

    public CloakThermalLiningItem(Properties properties, Mode mode) {
        super(properties.stacksTo(1));
        this.mode = mode;
    }

    public Mode mode() { return mode; }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(mode.effectKey()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.thermal_lining.use")
            .withStyle(ChatFormatting.GRAY));
        if (!ModList.get().isLoaded("cold_sweat")) {
            tooltip.add(Component.translatable("tooltip.worldsbeyond.thermal_lining.requires_cold_sweat")
                .withStyle(ChatFormatting.RED));
        }
    }

    public enum Mode {
        WARMING("warming", "warming_cloak_lining"),
        COOLING("cooling", "cooling_cloak_lining"),
        COMBINED("combined", "combined_cloak_lining");

        private final String id;
        private final String itemId;

        Mode(String id, String itemId) { this.id = id; this.itemId = itemId; }
        public String id() { return id; }
        public String itemId() { return itemId; }
        public String itemNameKey() { return "item.worldsbeyond." + itemId; }
        public String effectKey() { return "tooltip.worldsbeyond.thermal_lining.effect." + id; }

        public static Mode byId(String id) {
            if (id == null || id.isBlank()) return null;
            for (Mode mode : values()) {
                if (mode.id.equals(id) || mode.itemId.equals(id)) return mode;
            }
            return null;
        }
    }
}
