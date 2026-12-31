package com.worldsbeyond.core;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientKeyBindings {
    public static final KeyMapping SHOW_FLOOR = new KeyMapping(
        "key.worldsbeyond.show_floor",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_RIGHT_BRACKET,
        "key.categories.worldsbeyond"
    );

    public static final KeyMapping TOGGLE_WEAPON_SHEATH = new KeyMapping(
        "key.worldsbeyond.toggle_weapon_sheath_v2",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_B,
        "key.categories.worldsbeyond"
    );

    public static final KeyMapping TOGGLE_CLOAK_HOOD = new KeyMapping(
        "key.worldsbeyond.toggle_cloak_hood",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_H,
        "key.categories.worldsbeyond"
    );

    public static final KeyMapping OPEN_WEAPON_SHEATH_MENU = new KeyMapping(
        "key.worldsbeyond.open_weapon_sheath_menu",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_K,
        "key.categories.worldsbeyond"
    );

    public static final KeyMapping OPEN_CLOAK_WARDROBE = new KeyMapping(
        "key.worldsbeyond.open_cloak_wardrobe",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_J,
        "key.categories.worldsbeyond"
    );

    private ClientKeyBindings() {}

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(SHOW_FLOOR);
        event.register(TOGGLE_WEAPON_SHEATH);
        event.register(TOGGLE_CLOAK_HOOD);
        event.register(OPEN_WEAPON_SHEATH_MENU);
        event.register(OPEN_CLOAK_WARDROBE);
    }
}
