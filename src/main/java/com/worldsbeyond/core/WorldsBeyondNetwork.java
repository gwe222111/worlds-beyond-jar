package com.worldsbeyond.core;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class WorldsBeyondNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(WorldsBeyond.MOD_ID, "main"),
        () -> VERSION, VERSION::equals, VERSION::equals
    );
    private static int packetId = 0;

    private WorldsBeyondNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(RequestAtlas.class, packetId++)
            .encoder((msg, buf) -> {})
            .decoder(buf -> new RequestAtlas())
            .consumerMainThread(RequestAtlas::handle)
            .add();
        CHANNEL.messageBuilder(AtlasData.class, packetId++)
            .encoder(AtlasData::encode)
            .decoder(AtlasData::decode)
            .consumerMainThread(AtlasData::handle)
            .add();
    }

    public static void requestAtlas() {
        CHANNEL.sendToServer(new RequestAtlas());
    }

    private record RequestAtlas() {
        private static void handle(RequestAtlas message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                List<AtlasDiscovery.Marker> markers = AtlasDiscovery.discovered(player);
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AtlasData(markers));
            }
            context.setPacketHandled(true);
        }
    }

    public record AtlasData(List<AtlasDiscovery.Marker> markers) {
        private static void encode(AtlasData message, FriendlyByteBuf buf) {
            buf.writeVarInt(message.markers().size());
            for (AtlasDiscovery.Marker marker : message.markers()) {
                buf.writeUtf(marker.id());
                buf.writeUtf(marker.name());
                buf.writeVarInt(marker.floor());
                buf.writeUtf(marker.dimension());
                buf.writeInt(marker.x());
                buf.writeInt(marker.y());
                buf.writeInt(marker.z());
                buf.writeUtf(marker.kind());
            }
        }

        private static AtlasData decode(FriendlyByteBuf buf) {
            int count = Math.min(buf.readVarInt(), 512);
            List<AtlasDiscovery.Marker> markers = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                markers.add(new AtlasDiscovery.Marker(
                    buf.readUtf(128), buf.readUtf(256), buf.readVarInt(),
                    buf.readUtf(256), buf.readInt(), buf.readInt(), buf.readInt(),
                    buf.readUtf(64)
                ));
            }
            return new AtlasData(List.copyOf(markers));
        }

        private static void handle(AtlasData message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> com.worldsbeyond.client.AtlasScreen.open(message.markers()));
            context.setPacketHandled(true);
        }
    }
}
