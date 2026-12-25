package com.worldsbeyond.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Client-only handoff to the default Ryu's Atlas Map key binding. */
public final class RyuAtlasClientBridge {
    private RyuAtlasClientBridge() {}

    public static void openMap() {
        // Ryu documents M as its full-map key. Do not register a competing Worlds Beyond binding.
        KeyMapping.click(InputConstants.getKey(GLFW.GLFW_KEY_M, 0));
    }
}
