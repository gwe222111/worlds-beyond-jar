package com.worldsbeyond.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.worldsbeyond.core.WeaponSheathItem;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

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
        CompoundTag tag = stack.getTag();
        ItemStack stored = storedWeapon(tag);
        ItemStack animating = tag == null || !tag.contains(WeaponSheathItem.ANIMATING_WEAPON_TAG)
            ? ItemStack.EMPTY
            : ItemStack.of(tag.getCompound(WeaponSheathItem.ANIMATING_WEAPON_TAG).copy());
        int ticks = tag == null ? 0 : tag.getInt(WeaponSheathItem.ANIMATION_TICKS_TAG);

        poseStack.pushPose();
        if (renderLayerParent.getModel() instanceof HumanoidModel<?> humanoid) {
            humanoid.body.translateAndRotate(poseStack);
        }
        ICurioRenderer.translateIfSneaking(poseStack, wearer);
        ICurioRenderer.rotateIfSneaking(poseStack, wearer);

        if (!animating.isEmpty() && ticks > 0) {
            drawSheath(poseStack, buffers, light, false);
            renderTransitionWeapon(animating, tag.getString(WeaponSheathItem.ANIMATION_TYPE_TAG),
                ticks, wearer, poseStack, buffers, light);
        } else if (!stored.isEmpty()) {
            renderStoredWeapon(stored, wearer, poseStack, buffers, light);
        } else {
            drawSheath(poseStack, buffers, light, true);
        }
        poseStack.popPose();
    }

    private static ItemStack storedWeapon(CompoundTag tag) {
        if (tag == null || !tag.contains(WeaponSheathItem.STORED_WEAPON_TAG)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(tag.getCompound(WeaponSheathItem.STORED_WEAPON_TAG).copy());
    }

    private static void renderStoredWeapon(
        ItemStack weapon, LivingEntity wearer, PoseStack poseStack,
        MultiBufferSource buffers, int light
    ) {
        poseStack.pushPose();
        poseStack.translate(0.0F, -0.5F, 2.35F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-24.0F));
        drawWeaponSprite(weapon, wearer, poseStack, buffers, light, true);

        boolean ranged = weapon.getItem() instanceof BowItem
            || weapon.getItem() instanceof CrossbowItem;
        if (!ranged) {
            poseStack.translate(0.0F, 0.0F, 0.035F);
            drawSheathTexture(poseStack, buffers, light, -2.0F, -2.8F, 2.0F, 7.0F);
        } else {
            drawSheathTexture(poseStack, buffers, light, -2.0F, -7.0F, 2.0F, 7.0F);
        }
        poseStack.popPose();
    }

    private static void renderTransitionWeapon(
        ItemStack weapon, String animationType, int ticks, LivingEntity wearer,
        PoseStack poseStack, MultiBufferSource buffers, int light
    ) {
        float progress = 1.0F - Math.max(0, Math.min(
            WeaponSheathItem.ANIMATION_DURATION_TICKS, ticks))
            / (float) WeaponSheathItem.ANIMATION_DURATION_TICKS;
        boolean drawing = "DRAW".equals(animationType);
        float startX = drawing ? 0.0F : 5.0F;
        float endX = drawing ? 5.0F : 0.0F;
        float startY = drawing ? -0.5F : 2.0F;
        float endY = drawing ? 2.0F : -0.5F;
        float startZ = drawing ? 2.35F : 0.25F;
        float endZ = drawing ? 0.25F : 2.35F;
        float startRotation = drawing ? -24.0F : -50.0F;
        float endRotation = drawing ? -50.0F : -24.0F;

        poseStack.pushPose();
        poseStack.translate(lerp(startX, endX, progress),
            lerp(startY, endY, progress), lerp(startZ, endZ, progress));
        poseStack.mulPose(Axis.ZP.rotationDegrees(lerp(startRotation, endRotation, progress)));
        drawWeaponSprite(weapon, wearer, poseStack, buffers, light, true);
        poseStack.popPose();
    }

    private static float lerp(float start, float end, float amount) {
        return start + (end - start) * amount;
    }

    private static void drawWeaponSprite(
        ItemStack weapon, LivingEntity wearer, PoseStack poseStack,
        MultiBufferSource buffers, int light, boolean invert
    ) {
        BakedModel model = Minecraft.getInstance().getItemRenderer()
            .getModel(weapon, wearer.level(), wearer, wearer.getId());
        TextureAtlasSprite sprite = model.getParticleIcon();
        drawSprite(sprite, poseStack, buffers, light,
            -1.65F, -7.0F, 1.65F, 7.0F, invert);
    }

    private static void drawSheath(
        PoseStack poseStack, MultiBufferSource buffers, int light, boolean empty
    ) {
        poseStack.pushPose();
        poseStack.translate(0.0F, -0.5F, 2.35F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-24.0F));
        drawSheathTexture(poseStack, buffers, light,
            -2.0F, empty ? -7.0F : -7.0F, 2.0F, 7.0F);
        poseStack.popPose();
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

    private static void drawSheathTexture(
        PoseStack poseStack,
        MultiBufferSource buffers,
        int light,
        float left,
        float top,
        float right,
        float bottom
    ) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(SHEATH_TEXTURE));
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
