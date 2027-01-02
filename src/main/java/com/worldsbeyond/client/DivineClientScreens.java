package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;
import java.util.List;

public final class DivineClientScreens {
    private static DivineSelectionScreen selection;

    private DivineClientScreens() {}

    public static void openSelection() {
        openSelection(null);
    }

    /** Opens the patron chooser with the exact deity IDs approved by the server for this race. */
    public static void openSelection(List<String> allowedDeityIds) {
        selection = new DivineSelectionScreen(allowedDeityIds);
        AtlasSession.openSection(selection);
    }
}
