package com.worldsbeyond.client.anim;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Renders both forearms from the local player's live player model.
 * This uses the real skin and sleeve layers, including slim-arm skins,
 * rather than pretending a skin texture is a registered GUI sprite.
 */
public final class HandRenderer {
    private static final float ARM_SCALE = 3.35F;
    private static final int RENDER_Z = 230;

    private HandRenderer() {}

    public static void renderPair(GuiGraphics graphics, int cx, int cy,
                                  int bookW, int bookH, float spread, float tilt, long now) {
        renderPair(graphics, cx, cy, bookW, bookH, spread, tilt, now, 1.0F);
    }

    /** Alpha-aware variant used while the fully opened book fades into view. */
    public static void renderPair(GuiGraphics graphics, int cx, int cy,
                                  int bookW, int bookH, float spread, float tilt,
                                  long now, float alpha) {
        float visibility = Math.max(0.0F, Math.min(1.0F, alpha));
        if (visibility <= 0.01F) return;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) return;

        EntityRenderer<?> renderer = minecraft.getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer instanceof PlayerRenderer playerRenderer)) return;

        PlayerModel<?> model = playerRenderer.getModel();
        RenderType renderType = visibility >= 0.999F
            ? RenderType.entityCutoutNoCull(player.getSkinTextureLocation())
            : RenderType.entityTranslucent(player.getSkinTextureLocation());
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(renderType);

        int offset = Math.round(Math.max(0.0F, spread) * 0.25F);
        int leftX = cx - bookW / 2 - 10 - offset;
        int rightX = cx + bookW / 2 + 10 + offset;
        int handY = cy + bookH / 2 - 30;
        float sway = (float)Math.sin(now / 420.0D) * 1.5F;
        float grip = Math.max(0.0F, Math.min(1.0F, spread / 70.0F));

        renderOne(graphics, model.leftArm, model.leftSleeve, consumer,
            leftX, handY, true, grip, tilt, sway, visibility);
        renderOne(graphics, model.rightArm, model.rightSleeve, consumer,
            rightX, handY, false, grip, tilt, sway, visibility);

        buffers.endBatch(renderType);
    }

    private static void renderOne(GuiGraphics graphics, ModelPart arm, ModelPart sleeve,
                                  VertexConsumer consumer, int x, int y, boolean left,
                                  float grip, float tilt, float sway, float alpha) {
        float oldArmX = arm.xRot, oldArmY = arm.yRot, oldArmZ = arm.zRot;
        float oldSleeveX = sleeve.xRot, oldSleeveY = sleeve.yRot, oldSleeveZ = sleeve.zRot;
        graphics.pose().pushPose();
        try {
            arm.xRot = -1.05F + grip * 0.18F + sway * 0.002F;
            arm.yRot = left ? 0.12F : -0.12F;
            arm.zRot = left ? -0.52F + grip * 0.10F : 0.52F - grip * 0.10F;
            sleeve.xRot = arm.xRot;
            sleeve.yRot = arm.yRot;
            sleeve.zRot = arm.zRot;

            graphics.pose().translate(x, y + sway, RENDER_Z);
            graphics.pose().mulPose(Axis.ZP.rotation((left ? -1.0F : 1.0F) * (0.12F - tilt * 0.12F)));
            graphics.pose().scale(ARM_SCALE, ARM_SCALE, ARM_SCALE);
            arm.render(graphics.pose(), consumer, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
            sleeve.render(graphics.pose(), consumer, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
        } finally {
            graphics.pose().popPose();
            arm.xRot = oldArmX;
            arm.yRot = oldArmY;
            arm.zRot = oldArmZ;
            sleeve.xRot = oldSleeveX;
            sleeve.yRot = oldSleeveY;
            sleeve.zRot = oldSleeveZ;
        }
    }
}
