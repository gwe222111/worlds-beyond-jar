package com.worldsbeyond.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.worldsbeyond.core.CompactRangedCuriosCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Renders the original Eternal Tales item model as a compact off-hand weapon. */
public final class CompactRangedCurioRenderer implements ICurioRenderer {
    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
        ItemStack stack,
        SlotContext slotContext,
        PoseStack poseStack,
        RenderLayerParent<T, M> renderLayerParent,
        MultiBufferSource buffers,
        int light,
        float limbSwing,
        float limbSwingAmount,
        float partialTicks,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        if (!CompactRangedCuriosCompat.isCompactRangedWeapon(stack)) return;
        LivingEntity wearer = slotContext.entity();

        poseStack.pushPose();
        if (renderLayerParent.getModel() instanceof HumanoidModel<?> humanoid) {
            humanoid.body.translateAndRotate(poseStack);
            humanoid.leftArm.translateAndRotate(poseStack);
        }
        ICurioRenderer.translateIfSneaking(poseStack, wearer);
        ICurioRenderer.rotateIfSneaking(poseStack, wearer);
        poseStack.translate(-0.02F, 0.24F, -0.02F);
        poseStack.scale(0.52F, 0.52F, 0.52F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
            wearer, stack, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, true,
            poseStack, buffers, wearer.level(), light, OverlayTexture.NO_OVERLAY, wearer.getId());
        poseStack.popPose();
    }
}
