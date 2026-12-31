package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;

public final class DivineClientScreens {
    private static DivineSelectionScreen selection;

    private DivineClientScreens() {}

    public static void openSelection() {
        if (selection == null) selection = new DivineSelectionScreen();
        AtlasSession.openSection(selection);
    }
}
