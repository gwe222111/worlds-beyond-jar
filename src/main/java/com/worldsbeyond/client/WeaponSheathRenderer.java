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
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import java.util.Locale;

/**
 * Material-aware back display for Worlds Beyond's sheaths.
 * The visible case matches the equipped sheath material and the carried weapon archetype.
 */
public final class WeaponSheathRenderer implements ICurioRenderer {
    private static final String MOD_ID = "worldsbeyond";

    private record SheathVisual(
        ResourceLocation texture,
        float weaponWidth,
        float weaponHeight,
        float sheathWidth,
        float sheathHeight,
        float backRotation,
        float backOffsetY
    ) {}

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
        ItemStack stored = storedWeapon(tag, WeaponSheathItem.STORED_WEAPON_TAG);
        ItemStack secondary = storedWeapon(tag, WeaponSheathItem.SECONDARY_STORED_WEAPON_TAG);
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
            SheathVisual visual = visualFor(animating, stack);
            drawSheath(poseStack, buffers, light, visual);
            renderTransitionWeapon(animating,
                tag.getString(WeaponSheathItem.ANIMATION_TYPE_TAG), ticks,
                wearer, poseStack, buffers, light, visual);
        } else if (!stored.isEmpty() && !secondary.isEmpty()) {
            // Paired compact blades occupy two visible loops on the back harness.
            renderStoredWeapon(stored, wearer, poseStack, buffers, light, visualFor(stored, stack), -2.0F);
            renderStoredWeapon(secondary, wearer, poseStack, buffers, light,
                visualFor(secondary, stack), 2.0F);
        } else if (!stored.isEmpty()) {
            renderStoredWeapon(stored, wearer, poseStack, buffers, light,
                visualFor(stored, stack), 0.0F);
        } else if (!secondary.isEmpty()) {
            // The first loop may be empty after one blade is drawn; keep the remaining blade visible.
            renderStoredWeapon(secondary, wearer, poseStack, buffers, light,
                visualFor(secondary, stack), 0.0F);
        } else {
            drawSheath(poseStack, buffers, light, visualForEmptySheath(stack));
        }
        poseStack.popPose();
    }

    private static ItemStack storedWeapon(CompoundTag tag, String key) {
        if (tag == null || !tag.contains(key, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(tag.getCompound(key).copy());
    }

    private static SheathVisual visualForEmptySheath(ItemStack sheath) {
        String style = "sword";
        if (!sheath.isEmpty() && sheath.getItem() instanceof WeaponSheathItem sheathItem
            && sheathItem.weaponType() != null) {
            style = styleForPath(sheathItem.weaponType().id(), null);
        }
        return visualForStyle(style, materialId(sheath), isPaperSheath(sheath));
    }

    /**
     * Resolve the shape from the carried weapon, but take the texture material
     * from the actual sheath item (not from the weapon or a generic default).
     */
    private static SheathVisual visualFor(ItemStack weapon, ItemStack sheath) {
        String path = ForgeRegistries.ITEMS.getKey(weapon.getItem()) == null
            ? "" : ForgeRegistries.ITEMS.getKey(weapon.getItem()).getPath().toLowerCase(Locale.ROOT);
        String style = styleForPath(path, weapon);
        return visualForStyle(style, materialId(sheath), isPaperSheath(sheath));
    }

    private static String styleForPath(String path, ItemStack weapon) {
        if ((weapon != null && (weapon.getItem() instanceof BowItem
                || weapon.getItem() instanceof CrossbowItem))
            || containsAny(path, "bow", "crossbow")) {
            return "bow";
        }
        if ((weapon != null && weapon.getItem() instanceof TridentItem)
            || containsAny(path, "trident")) {
            return "trident";
        }
        if (containsAny(path, "greatsword", "great_sword", "claymore", "zweihander", "two_handed_sword")) {
            return "greatsword";
        }
        if (containsAny(path, "katana", "uchigatana", "tachi", "odachi")) return "katana";
        if (containsAny(path, "dagger", "knife", "kunai", "sai")) return "dagger";
        if (containsAny(path, "spear", "staff", "polearm", "halberd",
            "glaive", "lance", "pike", "scythe", "warglaive")) return "polearm";
        if ((weapon != null && weapon.getItem() instanceof AxeItem)
            || containsAny(path, "axe", "hatchet", "warhammer", "greathammer", "hammer", "mace")) {
            return "axe";
        }
        if ((weapon != null && weapon.getItem() instanceof SwordItem)
            || containsAny(path, "sword", "blade")) return "sword";
        return "sword";
    }

    private static SheathVisual visualForStyle(String style, String material, boolean paper) {
        ResourceLocation texture = paper
            ? ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/paper_weapon_sheath.png")
            : ResourceLocation.fromNamespaceAndPath(MOD_ID,
                "textures/entity/weapon_sheath_" + style + "_" + material + ".png");

        return switch (style) {
            case "greatsword" -> new SheathVisual(texture, 4.4F, 15.0F, 5.5F, 15.7F, -19.0F, -0.6F);
            case "katana" -> new SheathVisual(texture, 3.0F, 14.8F, 4.0F, 15.4F, -30.0F, -0.4F);
            case "dagger" -> new SheathVisual(texture, 2.5F, 8.0F, 3.4F, 9.0F, -20.0F, 1.2F);
            case "polearm" -> new SheathVisual(texture, 2.7F, 16.0F, 4.0F, 16.5F, -12.0F, -0.3F);
            case "trident" -> new SheathVisual(texture, 4.0F, 15.0F, 4.9F, 15.6F, -17.0F, -0.5F);
            case "axe" -> new SheathVisual(texture, 5.8F, 12.0F, 6.2F, 12.4F, -25.0F, 0.0F);
            case "bow" -> new SheathVisual(texture, 7.5F, 13.0F, 8.0F, 13.5F, -22.0F, -0.1F);
            default -> new SheathVisual(texture, 3.2F, 13.8F, 4.4F, 14.4F, -24.0F, -0.5F);
        };
    }

    private static String materialId(ItemStack sheath) {
        if (!sheath.isEmpty() && sheath.getItem() instanceof WeaponSheathItem item
            && !item.isDisposable()) {
            return item.material().id();
        }
        return "raw_hide";
    }

    private static boolean isPaperSheath(ItemStack sheath) {
        return !sheath.isEmpty() && sheath.getItem() instanceof WeaponSheathItem item
            && item.isDisposable();
    }

    private static boolean containsAny(String value, String... fragments) {
        for (String fragment : fragments) {
            if (value.contains(fragment)) return true;
        }
        return false;
    }

    private static void renderStoredWeapon(
        ItemStack weapon, LivingEntity wearer, PoseStack poseStack,
        MultiBufferSource buffers, int light, SheathVisual visual, float offsetX
    ) {
        poseStack.pushPose();
        poseStack.translate(offsetX, visual.backOffsetY(), 2.35F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(visual.backRotation()));
        drawWeaponSprite(weapon, wearer, poseStack, buffers, light,
            visual.weaponWidth(), visual.weaponHeight(), true);
        poseStack.translate(0.0F, 0.0F, 0.035F);
        drawSheathTexture(poseStack, buffers, light, visual.texture(),
            -visual.sheathWidth() / 2.0F, -visual.sheathHeight() / 2.0F,
            visual.sheathWidth() / 2.0F, visual.sheathHeight() / 2.0F);
        poseStack.popPose();
    }

    private static void renderTransitionWeapon(
        ItemStack weapon, String animationType, int ticks, LivingEntity wearer,
        PoseStack poseStack, MultiBufferSource buffers, int light, SheathVisual visual
    ) {
        float progress = 1.0F - Math.max(0, Math.min(
            WeaponSheathItem.ANIMATION_DURATION_TICKS, ticks))
            / (float) WeaponSheathItem.ANIMATION_DURATION_TICKS;
        boolean drawing = "DRAW".equals(animationType);
        float startX = drawing ? 0.0F : 5.0F;
        float endX = drawing ? 5.0F : 0.0F;
        float startY = drawing ? visual.backOffsetY() : 2.0F;
        float endY = drawing ? 2.0F : visual.backOffsetY();
        float startZ = drawing ? 2.35F : 0.25F;
        float endZ = drawing ? 0.25F : 2.35F;
        float startRotation = drawing ? visual.backRotation() : -50.0F;
        float endRotation = drawing ? -50.0F : visual.backRotation();

        poseStack.pushPose();
        poseStack.translate(lerp(startX, endX, progress),
            lerp(startY, endY, progress), lerp(startZ, endZ, progress));
        poseStack.mulPose(Axis.ZP.rotationDegrees(
            lerp(startRotation, endRotation, progress)));
        drawWeaponSprite(weapon, wearer, poseStack, buffers, light,
            visual.weaponWidth(), visual.weaponHeight(), true);
        poseStack.popPose();
    }

    private static float lerp(float start, float end, float amount) {
        return start + (end - start) * amount;
    }

    private static void drawWeaponSprite(
        ItemStack weapon, LivingEntity wearer, PoseStack poseStack,
        MultiBufferSource buffers, int light,
        float width, float height, boolean invert
    ) {
        BakedModel model = Minecraft.getInstance().getItemRenderer()
            .getModel(weapon, wearer.level(), wearer, wearer.getId());
        TextureAtlasSprite sprite = model.getParticleIcon(ModelData.EMPTY);
        drawSprite(sprite, poseStack, buffers, light,
            -width / 2.0F, -height / 2.0F, width / 2.0F, height / 2.0F, invert);
    }

    private static void drawSheath(
        PoseStack poseStack, MultiBufferSource buffers, int light, SheathVisual visual
    ) {
        poseStack.pushPose();
        poseStack.translate(0.0F, visual.backOffsetY(), 2.35F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(visual.backRotation()));
        drawSheathTexture(poseStack, buffers, light, visual.texture(),
            -visual.sheathWidth() / 2.0F, -visual.sheathHeight() / 2.0F,
            visual.sheathWidth() / 2.0F, visual.sheathHeight() / 2.0F);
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
            RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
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
        ResourceLocation texture,
        float left,
        float top,
        float right,
        float bottom
    ) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(texture));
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
