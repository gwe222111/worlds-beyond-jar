package com.worldsbeyond.core;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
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
        CHANNEL.messageBuilder(OpenDeitySelection.class, packetId++)
            .encoder((msg, buf) -> {})
            .decoder(buf -> new OpenDeitySelection())
            .consumerMainThread(OpenDeitySelection::handle)
            .add();
        CHANNEL.messageBuilder(ChooseDeity.class, packetId++)
            .encoder(ChooseDeity::encode)
            .decoder(ChooseDeity::decode)
            .consumerMainThread(ChooseDeity::handle)
            .add();
    }

    public static void requestAtlas() {
        CHANNEL.sendToServer(new RequestAtlas());
    }

    public static void openDeitySelection(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenDeitySelection());
    }

    public static void chooseDeity(String id) {
        CHANNEL.sendToServer(new ChooseDeity(id));
    }

    private record RequestAtlas() {
        private static void handle(RequestAtlas message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                List<AtlasDiscovery.Marker> markers = AtlasDiscovery.discovered(player);
                String patron = DivineProgress.getPatron(player);
                DivineCatalog.Deity deity = DivineCatalog.byId(patron);
                String patronName = deity == null ? "" : deity.name();
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new AtlasData(markers, patronName, DivineProgress.getFavor(player),
                        DivineProgress.getPoints(player)));
            }
            context.setPacketHandled(true);
        }
    }

    private record OpenDeitySelection() {
        private static void handle(OpenDeitySelection message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.DivineClientScreens.openSelection()));
            context.setPacketHandled(true);
        }
    }

    private record ChooseDeity(String id) {
        private static void encode(ChooseDeity message, FriendlyByteBuf buf) {
            buf.writeUtf(message.id(), 64);
        }

        private static ChooseDeity decode(FriendlyByteBuf buf) {
            return new ChooseDeity(buf.readUtf(64));
        }

        private static void handle(ChooseDeity message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                boolean chosen = DivineProgress.choosePatron(player, message.id());
                if (chosen) {
                    DivineCatalog.Deity deity = DivineCatalog.byId(message.id());
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "Твой покровитель: " + deity.name() + ". Выбор сохранён."));
                } else {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "Не удалось выбрать бога: выбор уже сделан или ID неверен."));
                    if (!DivineProgress.hasPatron(player)) openDeitySelection(player);
                }
            }
            context.setPacketHandled(true);
        }
    }

    public record AtlasData(List<AtlasDiscovery.Marker> markers, String patronName,
                            int favor, int points) {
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
            buf.writeUtf(message.patronName(), 128);
            buf.writeVarInt(message.favor());
            buf.writeVarInt(message.points());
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
            return new AtlasData(List.copyOf(markers), buf.readUtf(128),
                buf.readVarInt(), buf.readVarInt());
        }

        private static void handle(AtlasData message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.worldsbeyond.client.AtlasScreen.open(
                    message.markers(), message.patronName(), message.favor(), message.points())));
            context.setPacketHandled(true);
        }
    }
}
