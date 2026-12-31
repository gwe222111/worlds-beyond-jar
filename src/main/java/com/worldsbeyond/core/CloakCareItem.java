package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Consumable maintenance tool used on the player's currently equipped functional cloak. */
public final class CloakCareItem extends Item {
    private final Mode mode;

    public CloakCareItem(Properties properties, Mode mode) {
        super(properties);
        this.mode = mode;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack tool = player.getItemInHand(hand);
        if (level.isClientSide()) return InteractionResultHolder.sidedSuccess(tool, true);

        ItemStack cloak = CloakConditionSystem.findFunctionalCloak(player);
        if (cloak.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.worldsbeyond.cloak_care.no_cloak")
                .withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(tool);
        }

        if (!CloakConditionData.applyCare(cloak, mode)) {
            player.displayClientMessage(Component.translatable(
                "message.worldsbeyond.cloak_care.no_change").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResultHolder.fail(tool);
        }

        if (mode == Mode.HOOD_TOGGLE) {
            tool.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(hand));
        } else {
            tool.shrink(1);
        }
        player.displayClientMessage(Component.translatable(
            "message.worldsbeyond.cloak_care." + mode.id + ".success")
            .withStyle(ChatFormatting.GREEN), true);
        return InteractionResultHolder.sidedSuccess(tool, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.worldsbeyond.cloak_care." + mode.id)
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.worldsbeyond.cloak_care.apply")
            .withStyle(ChatFormatting.DARK_GRAY));
    }

    public enum Mode {
        REPAIR("repair"),
        WATERPROOF("waterproof"),
        REINFORCE("reinforce"),
        WASH("wash"),
        HOOD_TOGGLE("hood");

        private final String id;
        Mode(String id) { this.id = id; }
        public String id() { return id; }
    }
}
