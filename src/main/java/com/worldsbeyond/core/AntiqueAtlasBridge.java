package com.worldsbeyond.core;

import hunternif.mc.api.AtlasAPI;
import hunternif.mc.api.MarkerAPI;
import hunternif.mc.impl.atlas.item.AntiqueAtlasItems;
import hunternif.mc.impl.atlas.item.AtlasItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Connects Worlds Beyond's per-player discoveries to the matching player's
 * Antique Atlas instance. The authoritative discovery list remains in
 * Worlds Beyond player data; Antique Atlas is only the map presentation layer.
 */
public final class AntiqueAtlasBridge {
    private static final String SYNCED_MARKERS = "WorldsBeyondAntiqueAtlasMarkers";

    private AntiqueAtlasBridge() {}

    /** Use the player's stable UUID hash as their private atlas instance ID. */
    public static int atlasId(ServerPlayer player) {
        return player.getUUID().hashCode();
    }

    public static void ensureAtlasId(ItemStack stack, ServerPlayer player) {
        int id = atlasId(player);
        if (AtlasItem.getAtlasID(stack) != id) {
            AntiqueAtlasItems.Components.ATLAS_ID_DATA.setData(
                stack, new AntiqueAtlasItems.AtlasId(id));
        }
    }

    public static void syncDiscovered(ServerPlayer player) {
        for (AtlasDiscovery.Marker marker : AtlasDiscovery.discovered(player)) {
            addDiscovered(player, marker);
        }
    }

    public static void addDiscovered(ServerPlayer player, AtlasDiscovery.Marker marker) {
        ResourceLocation dimensionId = ResourceLocation.tryParse(marker.dimension());
        if (dimensionId == null || player.getServer() == null) return;

        ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION, dimensionId);
        ServerLevel markerLevel = player.getServer().getLevel(dimensionKey);
        if (markerLevel == null) return;

        CompoundTag playerData = player.getPersistentData();
        if (!playerData.contains(SYNCED_MARKERS, Tag.TAG_COMPOUND)) {
            playerData.put(SYNCED_MARKERS, new CompoundTag());
        }
        CompoundTag synced = playerData.getCompound(SYNCED_MARKERS);
        if (synced.getBoolean(marker.id())) return;

        ResourceLocation markerType = markerType(marker.kind());
        MarkerAPI api = AtlasAPI.getMarkerAPI();
        hunternif.mc.impl.atlas.marker.Marker added = api.putMarker(
            markerLevel,
            false,
            atlasId(player),
            markerType,
            Component.literal(marker.name()),
            marker.x(),
            marker.z()
        );
        if (added != null) {
            synced.putBoolean(marker.id(), true);
            playerData.put(SYNCED_MARKERS, synced);
        }
    }

    private static ResourceLocation markerType(String kind) {
        if (kind != null && kind.contains("BOSS")) {
            return ResourceLocation.fromNamespaceAndPath("antiqueatlas", "skull");
        }
        if (kind != null && kind.contains("SECRET")) {
            return ResourceLocation.fromNamespaceAndPath("antiqueatlas", "tower");
        }
        return ResourceLocation.fromNamespaceAndPath("antiqueatlas", "scroll");
    }
}
