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

    /**
     * Replace the cached atlas after the server sends fresh data without
     * disturbing the section currently displayed or its back-navigation stack.
     */
    public static void refreshAtlas(AtlasScreen screen) {
        atlas = screen;
        Deque<Screen> refreshed = new ArrayDeque<>();
        for (Screen entry : history) {
            refreshed.addLast(entry instanceof AtlasScreen ? screen : entry);
        }
        history.clear();
        history.addAll(refreshed);
    }

    /** End the session after the atlas has been fully closed. */
    public static void clear() {
        atlas = null;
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
