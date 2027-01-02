package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayDeque;
import java.util.Deque;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Keeps the open atlas and the section navigation stack alive on the client.
 * Floor, patron and story progress remain server-authoritative.
 */
public final class AtlasSession {
    private static AtlasScreen atlas;
    private static final Deque<Screen> history = new ArrayDeque<>();
    // The map view is persisted in the client's config directory so it survives
    // closing the game as well as closing/reopening the atlas.
    private static String mapViewDimension = "";
    private static double mapZoom = 1.0D;
    private static double mapPanX;
    private static double mapPanY;
    private static boolean mapViewLoaded;
    private static final Path MAP_VIEW_FILE = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get()
        .resolve("worldsbeyond-atlas-view.properties");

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
        // A first-time race/deity chooser can open during login before an atlas session exists.
        // Do not save the connecting/loading screen as a fake return destination.
        if (atlas != null && current != null && current != screen) {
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
        } else {
            // The same chooser screens are also used before the player owns an atlas session.
            Minecraft.getInstance().setScreen(null);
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
        persistMapView();
    }

    private static void ensureMapViewWorld(ClientLevel level) {
        if (level == null) return;
        String dimension = level.dimension().location().toString();
        if (!mapViewLoaded) {
            mapViewLoaded = true;
            loadMapView();
        }
        // Keep the saved view when the same dimension is recreated after a game
        // restart. A different dimension starts with a clean map view.
        if (!dimension.equals(mapViewDimension)) {
            mapViewDimension = dimension;
            mapZoom = 1.0D;
            mapPanX = 0.0D;
            mapPanY = 0.0D;
            persistMapView();
        }
    }

    private static void loadMapView() {
        if (!Files.isRegularFile(MAP_VIEW_FILE)) return;
        Properties properties = new Properties();
        try (java.io.Reader reader = Files.newBufferedReader(MAP_VIEW_FILE)) {
            properties.load(reader);
            mapViewDimension = properties.getProperty("dimension", "");
            mapZoom = clamp(parseDouble(properties.getProperty("zoom"), 1.0D), 0.75D, 2.5D);
            mapPanX = clamp(parseDouble(properties.getProperty("panX"), 0.0D), -1000.0D, 1000.0D);
            mapPanY = clamp(parseDouble(properties.getProperty("panY"), 0.0D), -1000.0D, 1000.0D);
        } catch (IOException | RuntimeException exception) {
            mapViewDimension = "";
            mapZoom = 1.0D;
            mapPanX = 0.0D;
            mapPanY = 0.0D;
        }
    }

    private static void persistMapView() {
        Properties properties = new Properties();
        properties.setProperty("dimension", mapViewDimension);
        properties.setProperty("zoom", Double.toString(mapZoom));
        properties.setProperty("panX", Double.toString(mapPanX));
        properties.setProperty("panY", Double.toString(mapPanY));
        try {
            Files.createDirectories(MAP_VIEW_FILE.getParent());
            try (java.io.Writer writer = Files.newBufferedWriter(MAP_VIEW_FILE)) {
                properties.store(writer, "Worlds Beyond Explorer Atlas map view");
            }
        } catch (IOException exception) {
            // A read-only config directory should not prevent the atlas from opening.
        }
    }

    private static double parseDouble(String value, double fallback) {
        if (value == null) return fallback;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public static boolean hasAtlas() {
        return atlas != null;
    }

    /** True only while the atlas screen itself is visible; used to distinguish opening from page turns. */
    public static boolean isAtlasVisible() {
        return atlas != null && Minecraft.getInstance().screen instanceof AtlasScreen;
    }
}
