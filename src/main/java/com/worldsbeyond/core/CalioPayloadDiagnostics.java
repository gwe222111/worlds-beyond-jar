package com.worldsbeyond.core;

import com.mojang.serialization.Codec;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.util.Mth;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

/**
 * Diagnostic for Calio's 1 MiB dynamic-registry login packet limit.
 *
 * Calio splits a registry between entries. A single encoded entry larger than
 * 1 MiB cannot be split by Calio and makes ClientboundCustomPayloadPacket fail.
 * This subscriber measures entries using the same NBT codec and packet framing.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CalioPayloadDiagnostics {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_PACKET_BYTES = 1_048_576;
    private static boolean reported;

    private CalioPayloadDiagnostics() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (reported || event.getPlayer() == null) return;
        reported = true;

        try {
            Class<?> managerClass = Class.forName(
                "io.github.edwinmindcraft.calio.common.registry.CalioDynamicRegistryManager");
            Method getInstance = managerClass.getMethod("getInstance", RegistryAccess.class);
            Object manager = getInstance.invoke(null, event.getPlayerList().getServer().registryAccess());
            Set<?> registryNames = (Set<?>) managerClass.getMethod("getRegistryNames").invoke(manager);
            Method getRegistry = managerClass.getMethod("get", ResourceKey.class);
            Method getCodec = managerClass.getMethod("getCodec", ResourceKey.class);

            LOGGER.info("[WorldsBeyond] Starting Calio 1 MiB payload diagnostic for {} dynamic registries.",
                registryNames.size());

            for (Object rawKey : registryNames) {
                ResourceKey<?> key = (ResourceKey<?>) rawKey;
                Registry<?> rawRegistry = (Registry<?>) getRegistry.invoke(manager, key);
                @SuppressWarnings("unchecked")
                Registry<Object> registry = (Registry<Object>) rawRegistry;
                @SuppressWarnings("unchecked")
                Codec<Object> codec = (Codec<Object>) getCodec.invoke(manager, key);
                List<Holder.Reference<Object>> entries = registry.holders()
                    .filter(Holder.Reference::isBound)
                    .map(holder -> (Holder.Reference<Object>) holder)
                    .toList();

                int largestEntryBytes = 0;
                String largestEntryId = "<none>";
                for (Holder.Reference<Object> holder : entries) {
                    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
                    try {
                        buffer.writeResourceLocation(key.location());
                        buffer.writeInt(0); // Calio packet start
                        buffer.writeInt(0); // Calio packet count
                        int headerBytes = buffer.writerIndex();

                        buffer.writeInt(registry.getId(holder.value()));
                        buffer.writeResourceLocation(holder.key().location());
                        buffer.writeWithCodec(NbtOps.INSTANCE, codec, holder.value());

                        int encodedBytes = buffer.writerIndex() - headerBytes;
                        if (encodedBytes > largestEntryBytes) {
                            largestEntryBytes = encodedBytes;
                            largestEntryId = holder.key().location().toString();
                        }
                        if (buffer.writerIndex() > MAX_PACKET_BYTES) {
                            LOGGER.error("[WorldsBeyond] CALIO OVERSIZED ENTRY: registry={}, entry={}, "
                                    + "encodedEntryBytes={}, packetBytes={}, limit={} bytes",
                                key.location(), holder.key().location(), encodedBytes,
                                buffer.writerIndex(), MAX_PACKET_BYTES);
                        }
                    } finally {
                        buffer.release();
                    }
                }

                LOGGER.info("[WorldsBeyond] Calio registry payload estimate: registry={}, entries={}, "
                        + "largestEntry={}, largestEntryBytes={}",
                    key.location(), entries.size(), largestEntryId, largestEntryBytes);
            }
            LOGGER.info("[WorldsBeyond] Calio payload diagnostic finished.");
        } catch (ClassNotFoundException ignored) {
            LOGGER.debug("[WorldsBeyond] Calio is not present; skipping payload diagnostic.");
        } catch (Throwable error) {
            LOGGER.error("[WorldsBeyond] Could not inspect Calio dynamic registry payloads.", error);
        }
    }
}
