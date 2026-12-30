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
        event.getToolTip().add(Component.literal("§7Тематика: " + deity.blessingSummary()));
        event.getToolTip().add(Component.literal("§e" + reward.effectDescription()));
        if (reward.type() == DivineEquipmentCatalog.RewardType.WEAPON) {
            event.getToolTip().add(Component.literal("§8Условие: держать это оружие в основной или второй руке."));
        } else {
            event.getToolTip().add(Component.literal("§8Условие: надеть все четыре части этого комплекта."));
        }
        event.getToolTip().add(Component.literal("§eПробуждение: §f80 уровень"));
        event.getToolTip().add(Component.literal("§6Усиление: §f211 уровень"));
        event.getToolTip().add(Component.literal("§cСовершенное пробуждение: §f364 уровень"));
        event.getToolTip().add(Component.literal("§8Бонусы работают только с этим покровителем."));
        event.getToolTip().add(Component.literal("§8После снятия награды бонус исчезает не позднее чем через 1 секунду."));
        event.getToolTip().add(Component.literal("§8Более сильные и более долгие равные эффекты зелий не перезаписываются."));
    }
}
