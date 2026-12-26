package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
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
    // Map view is client-session state: it survives closing/reopening the book,
    // but is reset when the player changes worlds.
    private static ClientLevel mapViewLevel;
    private static double mapZoom = 1.0D;
    private static double mapPanX;
    private static double mapPanY;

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

    public static double[] getMapView(ClientLevel level) {
        ensureMapViewWorld(level);
        return new double[] { mapZoom, mapPanX, mapPanY };
    }

    public static void saveMapView(ClientLevel level, double zoom, double panX, double panY) {
        ensureMapViewWorld(level);
        mapZoom = Math.max(0.75D, Math.min(2.5D, zoom));
        mapPanX = Math.max(-1000.0D, Math.min(1000.0D, panX));
        mapPanY = Math.max(-1000.0D, Math.min(1000.0D, panY));
    }

    private static void ensureMapViewWorld(ClientLevel level) {
        if (mapViewLevel != level) {
            mapViewLevel = level;
            mapZoom = 1.0D;
            mapPanX = 0.0D;
            mapPanY = 0.0D;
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
