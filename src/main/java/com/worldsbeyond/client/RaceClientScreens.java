package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;
import java.util.List;

/** Opens the native Worlds Beyond race-selection screen on the client. */
public final class RaceClientScreens {
    private RaceClientScreens() {}

    public static void open(List<String> allowedRaceIds) {
        Minecraft.getInstance().setScreen(new RaceSelectionScreen(allowedRaceIds));
    }
}
