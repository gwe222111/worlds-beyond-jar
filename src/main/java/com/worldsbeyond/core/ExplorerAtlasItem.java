package com.worldsbeyond.core;

import com.mojang.blaze3d.platform.InputConstants;
import com.worldsbeyond.client.ExplorerAtlasItemRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.ModList;
import org.lwjgl.glfw.GLFW;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

/** Animated 3D field atlas. With Ryu installed, using it forwards the open action to Ryu's map key. */
public final class ExplorerAtlasItem extends Item implements GeoItem {
    private static final RawAnimation OPEN_ANIMATION = RawAnimation.begin().thenPlayAndHold("animation.explorer_atlas.open");
    private static final RawAnimation CLOSE_ANIMATION = RawAnimation.begin().thenPlay("animation.explorer_atlas.close");
    private static final RawAnimation PAGE_TURN_ANIMATION = RawAnimation.begin().thenPlay("animation.explorer_atlas.page_turn");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ExplorerAtlasItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            triggerAnim(player, GeoItem.getOrAssignId(stack, serverLevel), "AtlasActions", "open");
        }
        if (level.isClientSide) {
            if (ModList.get().isLoaded("ryus_atlas")) {
                // Forward the action to the default M binding owned by Ryu's Atlas Map.
                // FREE_MAP mode is recommended so the Ryu map does not require its own atlas item.
                KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_M, 0));
            } else {
                // Preserve the original Worlds Beyond atlas as a compatibility fallback.
                WorldsBeyondNetwork.requestAtlas();
            }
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
