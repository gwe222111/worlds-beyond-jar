package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;

/**
 * Keeps the current atlas page alive while the player visits another book section.
 * The server remains authoritative for floor, patron and story progress updates.
 */
public final class AtlasSession {
    private static AtlasScreen atlas;

    private AtlasSession() {}

    public static void remember(AtlasScreen screen) {
        atlas = screen;
    }

    public static void returnToAtlas() {
        if (atlas != null) {
            Minecraft.getInstance().setScreen(atlas);
        }
    }

    public static boolean hasAtlas() {
        return atlas != null;
    }
}
