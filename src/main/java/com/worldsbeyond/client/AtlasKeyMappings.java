package com.worldsbeyond.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.worldsbeyond.core.WorldsBeyond;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AtlasKeyMappings {
    public static final KeyMapping OPEN_ATLAS = new KeyMapping(
        "key.worldsbeyond.open_atlas",
        KeyConflictContext.IN_GAME,
        KeyModifier.NONE,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_M,
        "key.categories.worldsbeyond"
    );

    private AtlasKeyMappings() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_ATLAS);
    }

    @Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class InputHandler {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
            while (OPEN_ATLAS.consumeClick()) {
                boolean hasAtlas = Minecraft.getInstance().player.getInventory().items.stream()
                    .anyMatch(stack -> stack.is(com.worldsbeyond.core.WorldsBeyondItems.EXPLORER_ATLAS.get()));
                if (hasAtlas) WorldsBeyondNetwork.requestAtlas();
                else Minecraft.getInstance().player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("Сначала возьми в инвентарь Атлас искателя."), true);
            }
        }
    }
}
