package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Per-player, server-saved map knowledge. Only discovered boss markers are returned. */
public final class AtlasDiscovery {
    private static final String ROOT = "WorldsBeyondAtlas";
    private static final String MARKERS = "BossMarkers";

    public record Marker(String id, String name, int floor, String dimension,
                         int x, int y, int z, String kind) {}

    private AtlasDiscovery() {}

    public static boolean discover(ServerPlayer player, Marker marker) {
        ListTag markers = markers(player);
        for (int i = 0; i < markers.size(); i++) {
            if (markers.getCompound(i).getString("Id").equals(marker.id())) return false;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", marker.id());
        tag.putString("Name", marker.name());
        tag.putInt("Floor", marker.floor());
        tag.putString("Dimension", marker.dimension());
        tag.putInt("X", marker.x());
        tag.putInt("Y", marker.y());
        tag.putInt("Z", marker.z());
        tag.putString("Kind", marker.kind());
        markers.add(tag);
        // A newly learned map marker fulfils the patron's exploration contract.
        DivineQuestSystem.recordExploration(player);
        return true;
    }

    public static List<Marker> discovered(ServerPlayer player) {
        List<Marker> result = new ArrayList<>();
        ListTag markers = markers(player);
        for (int i = 0; i < markers.size(); i++) {
            CompoundTag tag = markers.getCompound(i);
            result.add(new Marker(tag.getString("Id"), tag.getString("Name"),
                tag.getInt("Floor"), tag.getString("Dimension"),
                tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"),
                tag.getString("Kind")));
        }
        return List.copyOf(result);
    }

    public static String describe(ServerPlayer player) {
        List<Marker> known = discovered(player);
        if (known.isEmpty()) {
            return "В атласе пока нет найденных босс-локаций. Исследуй этажи, чтобы открывать отметки.";
        }
        StringBuilder text = new StringBuilder("Обнаруженные босс-локации:");
        for (Marker marker : known) {
            text.append("\nЭтаж ").append(marker.floor()).append(" — ")
                .append(marker.name()).append(" (").append(marker.kind()).append(") ")
                .append("[X ").append(marker.x()).append(", Y ").append(marker.y())
                .append(", Z ").append(marker.z()).append("]");
        }
        return text.toString();
    }

    private static ListTag markers(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT, Tag.TAG_COMPOUND)) data.put(ROOT, new CompoundTag());
        CompoundTag atlas = data.getCompound(ROOT);
        if (!atlas.contains(MARKERS, Tag.TAG_LIST)) atlas.put(MARKERS, new ListTag());
        return atlas.getList(MARKERS, Tag.TAG_COMPOUND);
    }
}
