package com.worldsbeyond.client;

import com.worldsbeyond.core.AtlasDiscovery;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class AtlasScreen extends Screen {
    private final List<AtlasDiscovery.Marker> markers;
    private final String patronName;
    private final int favor;
    private final int points;

    public AtlasScreen(List<AtlasDiscovery.Marker> markers, String patronName, int favor, int points) {
        super(Component.literal("Атлас искателя"));
        this.markers = List.copyOf(markers);
        this.patronName = patronName;
        this.favor = favor;
        this.points = points;
    }

    public static void open(List<AtlasDiscovery.Marker> markers, String patronName,
                            int favor, int points) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
            new AtlasScreen(markers, patronName, favor, points));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - 160;
        int top = height / 2 - 120;
        graphics.fill(left, top, left + 320, top + 240, 0xE8202924);
        graphics.fill(left + 4, top + 4, left + 316, top + 34, 0xFF344C3A);
        graphics.drawCenteredString(font, title, width / 2, top + 14, 0xFFFFFF);

        graphics.drawString(font, "Божественный путь", left + 14, top + 44, 0xFFFFD56A, false);
        if (patronName.isBlank()) {
            graphics.drawString(font, "Покровитель не выбран", left + 14, top + 59, 0xFFDDDDDD, false);
            graphics.drawString(font, "При следующем входе появится окно выбора.", left + 14, top + 73, 0xFFAAAAAA, false);
        } else {
            graphics.drawString(font, "Покровитель: " + patronName, left + 14, top + 59, 0xFFFFFFFF, false);
            graphics.drawString(font, "Благосклонность: " + favor + "   Очки пути: " + points,
                left + 14, top + 73, 0xFFB8C7B8, false);
            graphics.drawString(font, "Древо развития будет добавлено следующим этапом.",
                left + 14, top + 87, 0xFFAAAAAA, false);
        }

        graphics.drawString(font, "Открытые босс-локации", left + 14, top + 109, 0xFFE7D8A5, false);
        if (markers.isEmpty()) {
            graphics.drawCenteredString(font, "Пока нет обнаруженных босс-локаций.",
                width / 2, top + 148, 0xFFDDDDDD);
            graphics.drawCenteredString(font, "Исследуй этажи, чтобы открыть отметки.",
                width / 2, top + 164, 0xFFAAAAAA);
        } else {
            int y = top + 126;
            int max = Math.min(markers.size(), 5);
            for (int i = 0; i < max; i++) {
                AtlasDiscovery.Marker marker = markers.get(i);
                graphics.drawString(font, "Этаж " + marker.floor() + " — " + marker.name(),
                    left + 14, y, 0xFFFFD56A, false);
                graphics.drawString(font, marker.x() + ", " + marker.y() + ", " + marker.z(),
                    left + 205, y, 0xFFB8C7B8, false);
                y += 14;
            }
            if (markers.size() > max) {
                graphics.drawString(font, "И ещё " + (markers.size() - max) + "…",
                    left + 14, y + 2, 0xFFAAAAAA);
            }
        }

        graphics.drawCenteredString(font, "M — открыть атлас   •   Esc — закрыть",
            width / 2, top + 222, 0xFFBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
