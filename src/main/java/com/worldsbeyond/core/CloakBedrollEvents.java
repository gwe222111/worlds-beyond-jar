package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Converts a right-clicked cloak into a portable bedroll block without consuming its NBT. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CloakBedrollEvents {
    private CloakBedrollEvents() {}

    @SubscribeEvent
    public static void spreadCloakOnGround(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getFace() != Direction.UP) return;
        if (!(event.getEntity() instanceof ServerPlayer player)
            && !event.getLevel().isClientSide()) return;

        ItemStack held = event.getEntity().getItemInHand(InteractionHand.MAIN_HAND);
        if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(held)
            || CloakWardrobeService.isAppearanceOnly(held)) return;

        if (!CloakDurabilityService.isUsable(held)) {
            if (!event.getLevel().isClientSide()) {
                event.getEntity().displayClientMessage(
                    Component.literal("Этот плащ полностью изношен. Сначала почини его нитью."), true);
            }
            event.setCanceled(true);
            event.setUseBlock(Event.Result.DENY);
            event.setUseItem(Event.Result.DENY);
            return;
        }

        BlockPos supportPos = event.getPos();
        BlockPos targetPos = supportPos.above();
        BlockState support = event.getLevel().getBlockState(supportPos);
        if (!support.isFaceSturdy(event.getLevel(), supportPos, Direction.UP)
            || !event.getLevel().getBlockState(targetPos).canBeReplaced()) return;

        event.setCanceled(true);
        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);
        if (event.getLevel().isClientSide()) return;

        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
            || !(event.getEntity() instanceof ServerPlayer serverPlayer)) return;

        BlockState bedrollState = WorldsBeyondBlocks.CLOAK_BEDROLL.get().defaultBlockState()
            .setValue(CloakBedrollBlock.FACING, serverPlayer.getDirection().getOpposite());
        if (!level.setBlock(targetPos, bedrollState, 3)) return;

        if (level.getBlockEntity(targetPos) instanceof CloakBedrollBlockEntity bedroll) {
            bedroll.setCloak(held.copyWithCount(1));
            if (!serverPlayer.getAbilities().instabuild) held.shrink(1);
            serverPlayer.getInventory().setChanged();
            serverPlayer.sendSystemMessage(Component.literal(
                "Плащ расстелен как походная подстилка. ПКМ — лечь, Shift + ПКМ — свернуть и забрать."));
        } else {
            level.removeBlock(targetPos, false);
            serverPlayer.sendSystemMessage(Component.literal("Не удалось расстелить плащ: не создана подстилка."));
        }
    }
}
