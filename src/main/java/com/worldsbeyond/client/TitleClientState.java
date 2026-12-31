package com.worldsbeyond.client;

import com.worldsbeyond.core.TitleCatalog;

import java.util.Set;
import java.util.Map;

/** Read-only snapshot of title data received from the authoritative server. */
public final class TitleClientState {
    private static Set<String> unlocked = Set.of();
    private static String activeId = "";
    private static Map<String, TitleCatalog.Progress> progress = Map.of();

    private TitleClientState() {}

    public static void update(Set<String> unlockedIds, String active,
                              Map<String, TitleCatalog.Progress> titleProgress) {
        unlocked = Set.copyOf(unlockedIds);
        activeId = active == null ? "" : active;
        progress = titleProgress == null ? Map.of() : Map.copyOf(titleProgress);
    }

    public static Set<String> unlockedIds() { return unlocked; }
    public static boolean isUnlocked(String id) { return unlocked.contains(id); }
    public static boolean isActive(String id) { return id != null && id.equals(activeId); }
    public static String activeId() { return activeId; }
    public static TitleCatalog.Progress progress(String id) {
        return progress.getOrDefault(id, new TitleCatalog.Progress(0, 1));
    }
}
