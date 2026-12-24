package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A one-use talent tome that permanently unlocks its combat discipline. */
public final class TalentBookItem extends Item {
    private final String bookId;
    private final String chapterId;
    private final int requiredRank;

    public TalentBookItem(Properties properties, String bookId, String chapterId, int requiredRank) {
        super(properties.stacksTo(1));
        this.bookId = bookId;
        this.chapterId = chapterId;
        this.requiredRank = requiredRank;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, java.util.List<Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        for (int line = 1; line <= 3; line++) {
            tooltip.add(Component.translatable(
                "item.worldsbeyond.round_table_talent_book.tooltip." + line));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }

        if (!PlayerTalentProgress.hasStoryChapter(serverPlayer, chapterId)) {
            serverPlayer.sendSystemMessage(Component.literal(
                "Эта книга запечатана. Сначала заверши соответствующую сюжетную линию."));
            return InteractionResultHolder.fail(stack);
        }
        if (!PlayerTalentProgress.unlock(serverPlayer, bookId, requiredRank, true)) {
            if (PlayerTalentProgress.isUnlocked(serverPlayer, bookId)) {
                serverPlayer.sendSystemMessage(Component.literal("Эта школа талантов уже изучена."));
            } else {
                serverPlayer.sendSystemMessage(Component.literal(
                    "Твой ранг заданий пока недостаточно высок. Требуется ранг "
                        + rankName(requiredRank) + "."));
            }
            return InteractionResultHolder.fail(stack);
        }

        serverPlayer.sendSystemMessage(Component.literal(
            "Изучена книга талантов: " + TalentBookCatalog.byId(bookId).name()
                + ". Новая боевая специализация открыта."));
        stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    private static String rankName(int rank) {
        return switch (rank) {
            case 1 -> "D";
            case 2 -> "C";
            case 3 -> "B";
            case 4 -> "A";
            default -> "S";
        };
    }
}
