package com.worldsbeyond.core;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Opens the live Explorer Atlas map from the held item. */
public final class ExplorerAtlasItem extends Item {
    public ExplorerAtlasItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, java.util.List<net.minecraft.network.chat.Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        for (int line = 1; line <= 3; line++) {
            tooltip.add(net.minecraft.network.chat.Component.translatable(
                "item.worldsbeyond.explorer_atlas.tooltip." + line));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            WorldsBeyondNetwork.requestAtlas();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
