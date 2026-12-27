package com.worldsbeyond.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;
import com.worldsbeyond.core.WeaponSheathItem;

public final class WeaponSheathRenderer implements ICurioRenderer {
    private static final ResourceLocation SHEATH_TEXTURE =
        new ResourceLocation("worldsbeyond", "textures/entity/weapon_sheath.png");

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
        LivingEntity wearer = slotContext.entity();
        ItemStack weapon = storedWeapon(stack);

        poseStack.pushPose();
        if (renderLayerParent.getModel() instanceof HumanoidModel<?> humanoid) {
            humanoid.body.translateAndRotate(poseStack);
        }
        ICurioRenderer.translateIfSneaking(poseStack, wearer);
        ICurioRenderer.rotateIfSneaking(poseStack, wearer);

        // Model-space placement follows the torso, not the hand display transform.
        poseStack.translate(0.0F, -0.5F, 2.35F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-24.0F));

        if (!weapon.isEmpty()) {
            BakedModel model = Minecraft.getInstance().getItemRenderer()
                .getModel(weapon, wearer.level(), wearer, wearer.getId());
            TextureAtlasSprite sprite = model.getParticleIcon();
            boolean ranged = weapon.getItem() instanceof BowItem
                || weapon.getItem() instanceof CrossbowItem;
            drawSprite(sprite, poseStack, buffers, light,
                -1.65F, -7.0F, 1.65F, 7.0F, true);

            // A scabbard covers the blade for melee weapons; bows and crossbows
            // are carried as slung weapons rather than forced into a sword case.
            if (!ranged) {
                poseStack.pushPose();
                poseStack.translate(0.0F, 0.0F, 0.035F);
                drawTexture(SHEATH_TEXTURE, poseStack, buffers, light,
                    -2.0F, -2.8F, 2.0F, 7.0F);
                poseStack.popPose();
            }
        } else {
            drawTexture(SHEATH_TEXTURE, poseStack, buffers, light,
                -2.0F, -7.0F, 2.0F, 7.0F);
        }
        poseStack.popPose();
    }

    private static ItemStack storedWeapon(ItemStack sheath) {
        if (sheath.getTag() == null
            || !sheath.getTag().contains(WeaponSheathItem.STORED_WEAPON_TAG)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(sheath.getTag()
            .getCompound(WeaponSheathItem.STORED_WEAPON_TAG).copy());
    }

    private static void drawSprite(
        TextureAtlasSprite sprite,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int light,
        float left,
        float top,
        float right,
        float bottom,
        boolean flipVertical
    ) {
        VertexConsumer consumer = buffers.getBuffer(
            RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        float topV = flipVertical ? sprite.getV1() : sprite.getV0();
        float bottomV = flipVertical ? sprite.getV0() : sprite.getV1();

        vertex(consumer, matrix, normal, left, bottom, sprite.getU0(), bottomV, light);
        vertex(consumer, matrix, normal, left, top, sprite.getU0(), topV, light);
        vertex(consumer, matrix, normal, right, top, sprite.getU1(), topV, light);
        vertex(consumer, matrix, normal, right, bottom, sprite.getU1(), bottomV, light);
    }

    private static void drawTexture(
        ResourceLocation texture,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int light,
        float left,
        float top,
        float right,
        float bottom
    ) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(texture));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();

        vertex(consumer, matrix, normal, left, bottom, 0.0F, 1.0F, light);
        vertex(consumer, matrix, normal, left, top, 0.0F, 0.0F, light);
        vertex(consumer, matrix, normal, right, top, 1.0F, 0.0F, light);
        vertex(consumer, matrix, normal, right, bottom, 1.0F, 1.0F, light);
    }

    private static void vertex(
        VertexConsumer consumer,
        Matrix4f matrix,
        Matrix3f normal,
        float x,
        float y,
        float u,
        float v,
        int light
    ) {
        consumer.vertex(matrix, x, y, 0.0F)
            .color(255, 255, 255, 255)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light)
            .normal(normal, 0.0F, 0.0F, 1.0F)
            .endVertex();
    }
}
