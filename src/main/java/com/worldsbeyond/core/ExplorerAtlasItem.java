package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** First usable atlas prototype; a graphical map screen is a later client-side milestone. */
public final class ExplorerAtlasItem extends Item {
    public ExplorerAtlasItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Атлас искателя — этаж " + FloorProgress.get(serverPlayer) + "/100."
            ));
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                AtlasDiscovery.describe(serverPlayer)
            ));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
