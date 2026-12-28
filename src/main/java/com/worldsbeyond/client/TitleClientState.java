package com.worldsbeyond.client;

import java.util.Set;

/** Read-only snapshot of title data received from the authoritative server. */
public final class TitleClientState {
    private static Set<String> unlocked = Set.of();
    private static String activeId = "";

    private TitleClientState() {}

    public static void update(Set<String> unlockedIds, String active) {
        unlocked = Set.copyOf(unlockedIds);
        activeId = active == null ? "" : active;
    }

    public static Set<String> unlockedIds() { return unlocked; }
    public static boolean isUnlocked(String id) { return unlocked.contains(id); }
    public static boolean isActive(String id) { return id != null && id.equals(activeId); }
    public static String activeId() { return activeId; }
}
