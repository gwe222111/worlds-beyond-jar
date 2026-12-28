package com.worldsbeyond.client;

import com.worldsbeyond.core.ExplorerAtlasItem;
import com.worldsbeyond.core.WorldsBeyond;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** Geometry, texture and animation resources for the 3D Explorer Atlas. */
public final class ExplorerAtlasItemModel extends GeoModel<ExplorerAtlasItem> {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID, "geo/explorer_atlas.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID, "textures/item/explorer_atlas.png");
    private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID, "animations/explorer_atlas.animation.json");

    @Override public ResourceLocation getModelResource(ExplorerAtlasItem animatable) { return MODEL; }
    @Override public ResourceLocation getTextureResource(ExplorerAtlasItem animatable) { return TEXTURE; }
    @Override public ResourceLocation getAnimationResource(ExplorerAtlasItem animatable) { return ANIMATION; }
}
