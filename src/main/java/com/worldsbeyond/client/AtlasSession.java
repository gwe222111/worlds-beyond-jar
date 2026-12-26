package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Keeps the open atlas and the section navigation stack alive on the client.
 * Floor, patron and story progress remain server-authoritative.
 */
public final class AtlasSession {
    private static AtlasScreen atlas;
    private static final Deque<Screen> history = new ArrayDeque<>();

    private AtlasSession() {}

    public static void remember(AtlasScreen screen) {
        atlas = screen;
        history.clear();
    }

    public static void openSection(Screen screen) {
        Screen current = Minecraft.getInstance().screen;
        if (current != null && current != screen) {
            history.push(current);
        }
        if (atlas != null) WorldsBeyondNetwork.requestAtlasPageTurnAnimation();
        Minecraft.getInstance().setScreen(screen);
    }

    public static void returnToAtlas() {
        Screen previous = history.poll();
        if (previous != null) {
            if (atlas != null) WorldsBeyondNetwork.requestAtlasPageTurnAnimation();
            Minecraft.getInstance().setScreen(previous);
            if (previous instanceof AtlasScreen atlasScreen) atlasScreen.playReturnPageTurn();
        } else if (atlas != null) {
            Minecraft.getInstance().setScreen(atlas);
            atlas.playReturnPageTurn();
        }
    }

    public static boolean hasAtlas() {
        return atlas != null;
    }

    /** True only while the atlas screen itself is visible; used to distinguish opening from page turns. */
    public static boolean isAtlasVisible() {
        return atlas != null && Minecraft.getInstance().screen instanceof AtlasScreen;
    }
}
