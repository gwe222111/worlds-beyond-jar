package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;

public final class DivineClientScreens {
    private DivineClientScreens() {}

    public static void openSelection() {
        AtlasSession.openSection(new DivineSelectionScreen());
    }
}
