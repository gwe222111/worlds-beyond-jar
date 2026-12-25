package com.worldsbeyond.client;

import com.worldsbeyond.core.DivineCatalog;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Pantheon-themed patron selection. The server validates and stores the final choice. */
public final class DivineSelectionScreen extends Screen {
    private static final int PANEL = 0xE8171720;
    private DivineCatalog.Pantheon selectedPantheon = DivineCatalog.Pantheon.GREEK;
    private DivineCatalog.Deity selectedDeity = DivineCatalog.byPantheon(DivineCatalog.Pantheon.GREEK).get(0);
    private PantheonTheme theme = PantheonTheme.of(DivineCatalog.Pantheon.GREEK);

    public DivineSelectionScreen() {
        super(Component.literal("Выбор божественного покровителя"));
    }

    @Override
    protected void init() {
        clearWidgets();
        int left = Math.max(12, width / 2 - 390);
        int top = Math.max(38, height / 2 - 150);
        int pantheonX = left + 10;
        int pantheonY = top + 44;
        int pantheonW = 142;
        int pantheonH = 19;
        DivineCatalog.Pantheon[] pantheons = DivineCatalog.Pantheon.values();
        for (int i = 0; i < pantheons.length; i++) {
            DivineCatalog.Pantheon pantheon = pantheons[i];
            int y = pantheonY + i * 22;
            addRenderableWidget(Button.builder(Component.literal(pantheonName(pantheon)),
                b -> selectPantheon(pantheon)).bounds(pantheonX, y, pantheonW, pantheonH).build());
        }

        int deityX = left + 166;
        int deityY = top + 44;
        int deityW = 174;
        List<DivineCatalog.Deity> deities = DivineCatalog.byPantheon(selectedPantheon);
        for (int i = 0; i < deities.size(); i++) {
            DivineCatalog.Deity deity = deities.get(i);
            int y = deityY + i * 22;
            addRenderableWidget(Button.builder(Component.literal(deity.name()),
                b -> { selectedDeity = deity; init(); })
                .bounds(deityX, y, deityW, pantheonH).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Выбрать покровителя"), b -> {
            WorldsBeyondNetwork.chooseDeity(selectedDeity.id());
            onClose();
        }).bounds(left + 500, top + 254, 190, 24).build());
    }

    private void selectPantheon(DivineCatalog.Pantheon pantheon) {
        selectedPantheon = pantheon;
        theme = PantheonTheme.of(pantheon);
        selectedDeity = DivineCatalog.byPantheon(pantheon).get(0);
        init();
    }

    private static String pantheonName(DivineCatalog.Pantheon pantheon) {
        return switch (pantheon) {
            case GREEK -> "Греческий";
            case NORSE -> "Скандинавский";
            case EGYPTIAN -> "Египетский";
            case JAPANESE -> "Японский";
            case SLAVIC -> "Славянский";
            case CELTIC -> "Кельтский";
            case CHINESE -> "Китайский";
            case HINDU -> "Индийский";
            case AZTEC -> "Ацтекский";
            case MESOPOTAMIAN -> "Месопотамский";
            case POLYNESIAN -> "Полинезийский";
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int left = Math.max(12, width / 2 - 390);
        int top = Math.max(38, height / 2 - 150);
        int right = Math.min(width - 12, left + 710);
        int bottom = Math.min(height - 28, top + 290);

        g.fillGradient(0, 0, width, height, theme.backgroundTop(), theme.backgroundBottom());
        // Soft atmospheric bands and themed ornament lines.
        for (int i = 0; i < 7; i++) {
            int x = (i * 137 + 41) % Math.max(1, width);
            g.fill(x, 0, x + 2, height, theme.glow());
        }
        g.fill(left, top, right, bottom, PANEL);
        g.fill(left, top, right, top + 3, theme.accent());
        g.fill(left, bottom - 3, right, bottom, theme.accent());
        g.fill(left + 154, top + 34, left + 156, bottom - 12, theme.border());
        g.fill(left + 348, top + 34, left + 350, bottom - 12, theme.border());
        g.fill(left + 356, top + 38, right - 10, bottom - 12, theme.panel());

        g.drawCenteredString(font, "ВЫБОР ПОКРОВИТЕЛЯ", width / 2, top + 10, theme.title());
        g.drawCenteredString(font, pantheonName(selectedPantheon).toUpperCase() + " • " + theme.subtitle(),
            width / 2, top + 25, theme.text());

        g.drawString(font, "ПАНТЕОНЫ", left + 12, top + 34, theme.accent());
        g.drawString(font, "БОЖЕСТВА", left + 166, top + 34, theme.accent());
        g.drawString(font, "СВЯТИЛИЩЕ", left + 366, top + 34, theme.accent());

        // Pantheon-specific architectural silhouette behind the selected deity.
        int shrineX = left + 365;
        int shrineY = top + 55;
        drawPantheonArchitecture(g, shrineX, shrineY);
        g.fill(shrineX + 52, shrineY + 18, shrineX + 250, shrineY + 21, theme.border());
        g.fill(shrineX + 74, shrineY + 21, shrineX + 228, shrineY + 24, theme.accent());
        g.drawCenteredString(font, theme.emblem(), shrineX + 151, shrineY + 45, theme.title());
        g.drawCenteredString(font, selectedDeity.name(), shrineX + 151, shrineY + 75, theme.title());
        g.drawCenteredString(font, "✦ " + theme.motif() + " ✦", shrineX + 151, shrineY + 96, theme.accent());
        g.fill(shrineX + 25, shrineY + 120, shrineX + 277, shrineY + 122, theme.border());
        g.drawString(font, "Благословение", shrineX + 28, shrineY + 135, theme.accent());
        drawWrapped(g, selectedDeity.blessingSummary(), shrineX + 28, shrineY + 148, 246, theme.text());
        g.drawString(font, "Божественный путь", shrineX + 28, shrineY + 190, theme.accent());
        drawWrapped(g, theme.pathDescription(), shrineX + 28, shrineY + 203, 246, theme.text());

        super.render(g, mouseX, mouseY, partialTick);
    }

    /**
     * Draws a distinct low-contrast shrine silhouette for each mythology.
     * It deliberately uses vanilla GUI primitives so no external texture pack is required.
     */
    private void drawPantheonArchitecture(GuiGraphics g, int x, int y) {
        int a = theme.border();
        int b = theme.glow();
        int hi = theme.accent();
        // Shared altar base and side pillars frame every deity preview.
        g.fill(x + 35, y + 111, x + 267, y + 115, a);
        g.fill(x + 48, y + 115, x + 254, y + 119, hi);
        g.fill(x + 59, y + 119, x + 243, y + 123, a);
        switch (selectedPantheon) {
            case GREEK -> {
                g.fill(x + 58, y + 27, x + 67, y + 108, a);
                g.fill(x + 235, y + 27, x + 244, y + 108, a);
                for (int i = 0; i < 5; i++) {
                    g.fill(x + 56 + i * 2, y + 24, x + 69 + i * 2, y + 28, hi);
                    g.fill(x + 233 + i * 2, y + 24, x + 246 + i * 2, y + 28, hi);
                }
                g.fill(x + 50, y + 18, x + 252, y + 23, a);
                g.drawCenteredString(font, "△   OLYMPUS   △", x + 151, y + 7, hi);
            }
            case NORSE -> {
                g.fill(x + 48, y + 31, x + 52, y + 104, a);
                g.fill(x + 250, y + 31, x + 254, y + 104, a);
                g.drawCenteredString(font, "ᚠ ᚢ ᚦ ᚨ ᚱ ᚲ", x + 151, y + 8, hi);
                g.drawCenteredString(font, "ᛟ       ᛉ       ᛟ", x + 151, y + 105, hi);
            }
            case EGYPTIAN -> {
                for (int i = 0; i < 5; i++) {
                    g.fill(x + 65 + i * 13, y + 28 + i * 7, x + 86 + i * 13, y + 32 + i * 7, a);
                }
                g.fill(x + 92, y + 22, x + 210, y + 26, hi);
                g.drawCenteredString(font, "☼ 𓂀 ☼", x + 151, y + 8, hi);
            }
            case JAPANESE -> {
                g.fill(x + 49, y + 23, x + 253, y + 28, a);
                g.fill(x + 59, y + 28, x + 65, y + 104, hi);
                g.fill(x + 237, y + 28, x + 243, y + 104, hi);
                g.fill(x + 39, y + 18, x + 263, y + 22, hi);
                g.drawCenteredString(font, "鳥居  •  桜  •  神", x + 151, y + 7, hi);
            }
            case SLAVIC -> {
                g.fill(x + 147, y + 18, x + 155, y + 108, a);
                for (int i = 0; i < 4; i++) {
                    g.fill(x + 151 - (i + 1) * 18, y + 31 + i * 15, x + 151, y + 35 + i * 15, b);
                    g.fill(x + 151, y + 31 + i * 15, x + 151 + (i + 1) * 18, y + 35 + i * 15, b);
                }
                g.drawCenteredString(font, "☀  ДРЕВО ЖИЗНИ  ☀", x + 151, y + 7, hi);
            }
            case CELTIC -> {
                g.drawCenteredString(font, "✥  ✥  ✥  ✥  ✥", x + 151, y + 8, hi);
                for (int i = 0; i < 4; i++) {
                    g.fill(x + 54 + i * 7, y + 30 + i * 17, x + 58 + i * 7, y + 100, a);
                    g.fill(x + 244 - i * 7, y + 30 + i * 17, x + 248 - i * 7, y + 100, a);
                }
            }
            case CHINESE -> {
                g.fill(x + 49, y + 25, x + 253, y + 30, hi);
                g.fill(x + 61, y + 30, x + 67, y + 105, a);
                g.fill(x + 235, y + 30, x + 241, y + 105, a);
                g.fill(x + 39, y + 18, x + 263, y + 22, a);
                g.drawCenteredString(font, "龍  •  天宮  •  龍", x + 151, y + 7, hi);
            }
            case HINDU -> {
                for (int i = 0; i < 4; i++) {
                    int inset = i * 12;
                    g.fill(x + 151 - 45 + inset, y + 24 + inset / 2, x + 151 + 45 - inset, y + 27 + inset / 2, a);
                }
                g.drawCenteredString(font, "ॐ  ◇  ॐ  ◇  ॐ", x + 151, y + 8, hi);
            }
            case AZTEC -> {
                for (int i = 0; i < 5; i++) {
                    g.fill(x + 78 + i * 10, y + 28 + i * 7, x + 224 - i * 10, y + 32 + i * 7, a);
                }
                g.drawCenteredString(font, "◉  СОЛНЕЧНЫЙ ХРАМ  ◉", x + 151, y + 8, hi);
            }
            case MESOPOTAMIAN -> {
                for (int i = 0; i < 5; i++) {
                    int inset = i * 10;
                    g.fill(x + 58 + inset, y + 28 + i * 9, x + 244 - inset, y + 32 + i * 9, a);
                }
                g.drawCenteredString(font, "𒀭  ВАВИЛОН  𒀭", x + 151, y + 8, hi);
            }
            case POLYNESIAN -> {
                for (int i = 0; i < 4; i++) {
                    g.fill(x + 50, y + 34 + i * 17, x + 252, y + 37 + i * 17, b);
                }
                g.drawCenteredString(font, "≈  ОКЕАН  ≈  ВУЛКАН  ≈", x + 151, y + 8, hi);
            }
        }
        // Fine corner marks make the selected pantheon's color identity visible in the frame.
        g.fill(x + 25, y + 14, x + 31, y + 20, a);
        g.fill(x + 271, y + 14, x + 277, y + 20, a);
        g.fill(x + 25, y + 108, x + 31, y + 114, hi);
        g.fill(x + 271, y + 108, x + 277, y + 114, hi);
    }

    private void drawWrapped(GuiGraphics g, String value, int x, int y, int maxWidth, int color) {
        StringBuilder line = new StringBuilder();
        for (String word : value.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (font.width(candidate) > maxWidth && line.length() > 0) {
                g.drawString(font, line.toString(), x, y, color);
                y += 11;
                line = new StringBuilder(word);
            } else line = new StringBuilder(candidate);
        }
        if (line.length() > 0) g.drawString(font, line.toString(), x, y, color);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }

    private record PantheonTheme(int backgroundTop, int backgroundBottom, int panel, int accent,
                                 int border, int glow, int title, int text, String subtitle,
                                 String emblem, String motif, String pathDescription) {
        static PantheonTheme of(DivineCatalog.Pantheon pantheon) {
            return switch (pantheon) {
                case GREEK -> new PantheonTheme(0xFF172B50,0xFF080D1C,0xE8262635,0xFFFFD36A,0xFFB88A42,0x443F9BFF,0xFFFFE6A0,0xFFE8E8F0,"Олимп и мраморные храмы","♜","МОЛНИИ • ОЛИМП","Путь силы, мудрости и небесного порядка.");
                case NORSE -> new PantheonTheme(0xFF17344B,0xFF080F1A,0xE8202C38,0xFF9BCDE8,0xFF7898B4,0x4437BCEB,0xFFE2F5FF,0xFFD8E5EF,"Асгард и рунические залы","ᚱ","РУНЫ • ИГГДРАСИЛЬ","Путь стойкости, судьбы и древних рун.");
                case EGYPTIAN -> new PantheonTheme(0xFF68451F,0xFF1D130D,0xE834281C,0xFFFFD36B,0xFFB68A42,0x44F5B942,0xFFFFE9A8,0xFFF0DFC0,"Пески и храмы Ра","☼","СОЛНЦЕ • ПЕСКИ","Путь солнца, загробных тайн и вечной жизни.");
                case JAPANESE -> new PantheonTheme(0xFF542B43,0xFF160F20,0xE82B1C2A,0xFFFF777D,0xFFC44D59,0x44FF658B,0xFFFFD9D9,0xFFF4E4E8,"Сакура и святилища ками","鳥","САКУРА • ДУХИ","Путь гармонии, стихий и духовного равновесия.");
                case SLAVIC -> new PantheonTheme(0xFF29452E,0xFF101A14,0xE8223023,0xFFFFC45C,0xFF9B7138,0x4446C56B,0xFFFFE1A0,0xFFE3EBD9,"Священные леса и капища","☀","ЛЕС • ГРОМ","Путь природы, ремесла и сил древнего мира.");
                case CELTIC -> new PantheonTheme(0xFF1D493C,0xFF091A17,0xE8203029,0xFF9EE3A8,0xFF6FA77B,0x4439D18B,0xFFD7FFE0,0xFFE0EEE3,"Туманные рощи друидов","✥","РУНЫ • ДРЕВЕСА","Путь природы, магии и древних клятв.");
                case CHINESE -> new PantheonTheme(0xFF632B2A,0xFF1B1018,0xE82E1C20,0xFFFFD36A,0xFFC75A42,0x44F04C36,0xFFFFE5A1,0xFFF4E2D6,"Небесные дворцы и драконы","龍","ДРАКОНЫ • НЕБО","Путь небесного порядка, удачи и драконьей силы.");
                case HINDU -> new PantheonTheme(0xFF54316A,0xFF160E22,0xE82B1D36,0xFFFFB45C,0xFFB77AD8,0x447F45D6,0xFFFFD9A2,0xFFEFE1F4,"Небесные мандалы и лотосы","ॐ","МАНДАЛЫ • ЛОТОС","Путь созидания, сохранения и преображения.");
                case AZTEC -> new PantheonTheme(0xFF18504D,0xFF0A171B,0xE820302D,0xFFFFB65C,0xFFB66B3C,0x4435D6C1,0xFFFFD99C,0xFFE6E9D8,"Храмы солнца в джунглях","◉","СОЛНЦЕ • КАМЕНЬ","Путь солнца, жертвенной отваги и стихий.");
                case MESOPOTAMIAN -> new PantheonTheme(0xFF263F69,0xFF0B1221,0xE8222938,0xFF80C8E8,0xFFB68A55,0x444C8CE0,0xFFE1F4FF,0xFFE0E6EF,"Вавилон и древние зиккураты","𒀭","ЗВЁЗДЫ • КЛИНОПИСЬ","Путь древней мудрости, закона и царской силы.");
                case POLYNESIAN -> new PantheonTheme(0xFF14505A,0xFF071820,0xE81B3035,0xFFFF9872,0xFF65B9B0,0x4437D5D0,0xFFFFD7C6,0xFFE0F3EF,"Океанические острова и вулканы","◈","ОКЕАН • ВУЛКАН","Путь океана, огня и первозданной природы.");
            };
        }
    }
}
