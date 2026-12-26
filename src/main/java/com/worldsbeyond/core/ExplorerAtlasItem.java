package com.worldsbeyond.core;

import com.worldsbeyond.client.ExplorerAtlasItemRenderer;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import hunternif.mc.impl.atlas.item.AtlasItem;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

/**
 * Worlds Beyond's animated 3D atlas item. Extending Antique Atlas' AtlasItem
 * lets the same physical item open and update the Antique Atlas map.
 */
public final class ExplorerAtlasItem extends AtlasItem implements GeoItem {
    private static final RawAnimation OPEN_ANIMATION = RawAnimation.begin().thenPlayAndHold("animation.explorer_atlas.open");
    private static final RawAnimation CLOSE_ANIMATION = RawAnimation.begin().thenPlay("animation.explorer_atlas.close");
    private static final RawAnimation PAGE_TURN_ANIMATION = RawAnimation.begin().thenPlay("animation.explorer_atlas.page_turn");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ExplorerAtlasItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            private ExplorerAtlasItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new ExplorerAtlasItemRenderer();
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "AtlasActions", 0, state ->
            software.bernie.geckolib.core.object.PlayState.STOP)
            .triggerableAnim("open", OPEN_ANIMATION)
            .triggerableAnim("close", CLOSE_ANIMATION)
            .triggerableAnim("page_turn", PAGE_TURN_ANIMATION));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            AntiqueAtlasBridge.ensureAtlasId(stack, player);
        }
        // Antique Atlas scans and persists map tiles from its normal item tick.
        super.inventoryTick(stack, level, entity, slot, selected);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            if (player instanceof ServerPlayer serverPlayer) {
                AntiqueAtlasBridge.ensureAtlasId(stack, serverPlayer);
                AntiqueAtlasBridge.syncDiscovered(serverPlayer);
            }
            // The GUI owns the opening transition. Do not start a second held-item
            // animation here, otherwise the cover appears to open twice.
        }
        // Open Worlds Beyond' own atlas screen. Antique Atlas remains the map-data
        // backend; its default GUI is intentionally not used so our tabs and 3D book
        // presentation stay available.
        if (level.isClientSide) {
            WorldsBeyondNetwork.requestAtlasOpenAnimation();
            WorldsBeyondNetwork.requestAtlas();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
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
}
