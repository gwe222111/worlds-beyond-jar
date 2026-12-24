package com.worldsbeyond.client;

import com.worldsbeyond.core.AtlasDiscovery;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class AtlasScreen extends Screen {
    private final List<AtlasDiscovery.Marker> markers;

    public AtlasScreen(List<AtlasDiscovery.Marker> markers) {
        super(Component.literal("Атлас искателя"));
        this.markers = List.copyOf(markers);
    }

    public static void open(List<AtlasDiscovery.Marker> markers) {
        net.minecraft.client.Minecraft.getInstance().setScreen(new AtlasScreen(markers));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int left = this.width / 2 - 150;
        int top = this.height / 2 - 105;
        graphics.fill(left, top, left + 300, top + 210, 0xE8202924);
        graphics.fill(left + 4, top + 4, left + 296, top + 34, 0xFF344C3A);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 14, 0xFFFFFF);
        graphics.drawString(this.font, "Открытые босс-локации", left + 14, top + 45, 0xFFE7D8A5, false);

        if (markers.isEmpty()) {
            graphics.drawCenteredString(this.font,
                "Пока нет обнаруженных босс-локаций.", this.width / 2, top + 85, 0xFFDDDDDD);
            graphics.drawCenteredString(this.font,
                "Исследуй этажи, чтобы открыть отметки.", this.width / 2, top + 101, 0xFFAAAAAA);
        } else {
            int y = top + 64;
            int max = Math.min(markers.size(), 7);
            for (int i = 0; i < max; i++) {
                AtlasDiscovery.Marker marker = markers.get(i);
                String line = "Этаж " + marker.floor() + " — " + marker.name();
                graphics.drawString(this.font, line, left + 14, y, 0xFFFFD56A, false);
                graphics.drawString(this.font,
                    marker.x() + ", " + marker.y() + ", " + marker.z(),
                    left + 170, y, 0xFFB8C7B8, false);
                y += 17;
            }
            if (markers.size() > max) {
                graphics.drawString(this.font, "И ещё " + (markers.size() - max) + "…",
                    left + 14, y + 2, 0xFFAAAAAA, false);
            }
        }

        graphics.drawCenteredString(this.font, "M — открыть атлас   •   Esc — закрыть",
            this.width / 2, top + 188, 0xFFBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
