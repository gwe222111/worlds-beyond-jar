package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.resource.PathPackResources;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Registers Worlds Beyond's bundled SimplySwords Epicfied animation profile
 * as an automatically enabled built-in server datapack.
 *
 * The profile is only exposed when Epic Fight and the Core animation assets
 * are both present, so a base Worlds Beyond installation never references
 * animation identifiers supplied by an absent optional library.
 */
@Mod.EventBusSubscriber(modid = "worldsbeyond", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EpicfiedDatapack {
    private static final String CORE_ASSET =
            "assets/reimportrob/animmodels/animations/biped/asanginxst_old_sword_auto1.json";

    private EpicfiedDatapack() {
    }

    @SubscribeEvent
    public static void registerBuiltInPack(final AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA
                || !ModList.get().isLoaded("epicfight")
                || !isEpicfiedCorePresent()) {
            return;
        }

        Path packPath = ModList.get()
                .getModFileById("worldsbeyond")
                .getFile()
                .findResource("resources/worldsbeyond/epicfied");

        Pack pack = Pack.readMetaAndCreate(
                "worldsbeyond/simplyswords_epicfied",
                Component.literal("Worlds Beyond: SimplySwords Epicfied"),
                true,
                packId -> new PathPackResources(packId, true, packPath),
                PackType.SERVER_DATA,
                Pack.Position.TOP,
                PackSource.BUILT_IN
        );

        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }

    private static boolean isEpicfiedCorePresent() {
        return ModList.get().getModFiles().stream().anyMatch(modFile ->
                Files.isRegularFile(modFile.getFile().findResource(CORE_ASSET)));
    }
}
