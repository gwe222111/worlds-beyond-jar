package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Explorer Atlas item.
 *
 * The inventory/hand icon intentionally uses the vanilla generated 2D item model.
 * Atlas page-turn animation belongs to the atlas screen, not to the item renderer.
 */
public final class ExplorerAtlasItem extends hunternif.mc.impl.atlas.item.AtlasItem {
    public ExplorerAtlasItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            AntiqueAtlasBridge.ensureAtlasId(stack, player);
        }
        // Keep Antique Atlas map discovery and synchronization.
        super.inventoryTick(stack, level, entity, slot, selected);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
            AntiqueAtlasBridge.ensureAtlasId(stack, serverPlayer);
            AntiqueAtlasBridge.syncDiscovered(serverPlayer);
        }
        if (level.isClientSide) {
            WorldsBeyondNetwork.requestAtlas();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, java.util.List<Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        for (int line = 1; line <= 3; line++) {
            tooltip.add(Component.translatable("item.worldsbeyond.explorer_atlas.tooltip." + line));
        }
    }
}
