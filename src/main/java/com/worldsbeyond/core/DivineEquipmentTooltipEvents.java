package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only tooltip details for deity-bound Hazen reward items. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT)
public final class DivineEquipmentTooltipEvents {
    private static final String ITEM_DEITY_KEY = "WorldsBeyondDivineDeity";

    private DivineEquipmentTooltipEvents() {}

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.hasTag()) return;
        CompoundTag tag = stack.getTag();
        String deityId = tag.getString(ITEM_DEITY_KEY);
        if (deityId.isEmpty()) return;

        DivineEquipmentCatalog.Reward reward = DivineEquipmentCatalog.byDeityId(deityId);
        DivineCatalog.Deity deity = DivineCatalog.byId(deityId);
        if (reward == null || deity == null) return;
        event.getToolTip().add(Component.literal("§6Божественная награда: " + deity.name()));
        event.getToolTip().add(Component.literal("§7" + reward.effectDescription()));
        event.getToolTip().add(Component.literal("§8Активна при выборе этого покровителя; пробуждение с "
            + DivineEquipmentSystem.EFFECT_LEVEL + " уровня."));
    }
}
