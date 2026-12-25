package com.worldsbeyond.client;

import com.worldsbeyond.core.DivineCatalog;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Responsive patron selection screen. The server validates and stores the final choice. */
public final class DivineSelectionScreen extends Screen {
    private static final int PANEL = 0xE8171720;
    private static final int PAGE_SIZE = 6;
    private DivineCatalog.Pantheon selectedPantheon = DivineCatalog.Pantheon.GREEK;
    private DivineCatalog.Deity selectedDeity = DivineCatalog.byPantheon(DivineCatalog.Pantheon.GREEK).get(0);
    private PantheonTheme theme = PantheonTheme.of(DivineCatalog.Pantheon.GREEK);
    private int pantheonPage;
    private int deityPage;
    private boolean compact;
    private ArmorStand godPreview;

    public DivineSelectionScreen() {
        super(Component.literal("Выбор божественного покровителя"));
    }

    @Override
    protected void init() {
        clearWidgets();
        refreshGodPreview();
        compact = width < 720 || height < 360;
        int panelW = Math.min(710, width - 16);
        int panelH = Math.min(290, height - 16);
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;
        if (!compact) buildWide(left, top, panelW, panelH);
        else buildCompact(left, top, panelW, panelH);
    }

    private void buildWide(int left, int top, int panelW, int panelH) {
        int listY = top + 55;
        int listH = panelH - 100;
        addPagedButtons(DivineCatalog.Pantheon.values().length, PAGE_SIZE, pantheonPage,
            left + 10, listY, 142, 20, 22, i -> pantheonName(DivineCatalog.Pantheon.values()[i]), i -> selectPantheon(DivineCatalog.Pantheon.values()[i]),
            page -> { pantheonPage = page; init(); });
        List<DivineCatalog.Deity> deities = DivineCatalog.byPantheon(selectedPantheon);
        addPagedButtons(deities.size(), PAGE_SIZE, deityPage, left + 166, listY, 174, 20, 22,
            i -> deities.get(i).name(), i -> { selectedDeity = deities.get(i); init(); },
            page -> { deityPage = page; init(); });
        addRenderableWidget(Button.builder(Component.literal("Выбрать покровителя"), b -> {
            WorldsBeyondNetwork.chooseDeity(selectedDeity.id());
            onClose();
        }).bounds(left + panelW - 200, top + panelH - 34, 190, 24).build());
    }

    private void buildCompact(int left, int top, int panelW, int panelH) {
        int innerW = panelW - 20;
        int gap = 4;
        int colW = Math.max(40, (panelW - 76 - gap) / 2);
        int y = top + 43;
        int pCount = DivineCatalog.Pantheon.values().length;
        int pPages = (pCount + 5) / 6;
        addRenderableWidget(Button.builder(Component.literal("‹"), b -> { pantheonPage = Math.max(0, pantheonPage - 1); init(); })
            .bounds(left + 10, y, 22, 18).build());
        addRenderableWidget(Button.builder(Component.literal("›"), b -> { pantheonPage = Math.min(pPages - 1, pantheonPage + 1); init(); })
            .bounds(left + panelW - 32, y, 22, 18).build());
        int pStart = pantheonPage * 6;
        DivineCatalog.Pantheon[] pantheons = DivineCatalog.Pantheon.values();
        for (int slot = 0; slot < 6 && pStart + slot < pCount; slot++) {
            int index = pStart + slot;
            int x = left + 38 + (slot % 2) * (colW + gap);
            int by = y + (slot / 2) * 17;
            DivineCatalog.Pantheon p = pantheons[index];
            addRenderableWidget(Button.builder(Component.literal(pantheonName(p)),
                b -> selectPantheon(p)).bounds(x, by, colW, 16).build());
        }

        int deityY = y + 61;
        List<DivineCatalog.Deity> deities = DivineCatalog.byPantheon(selectedPantheon);
        int dPages = Math.max(1, (deities.size() + 3) / 4);
        addRenderableWidget(Button.builder(Component.literal("‹"), b -> { deityPage = Math.max(0, deityPage - 1); init(); })
            .bounds(left + 10, deityY, 22, 18).build());
        addRenderableWidget(Button.builder(Component.literal("›"), b -> { deityPage = Math.min(dPages - 1, deityPage + 1); init(); })
            .bounds(left + panelW - 32, deityY, 22, 18).build());
        int dStart = deityPage * 4;
        for (int slot = 0; slot < 4 && dStart + slot < deities.size(); slot++) {
            DivineCatalog.Deity deity = deities.get(dStart + slot);
            int by = deityY + 18 + slot * 17;
            addRenderableWidget(Button.builder(Component.literal(deity.name()),
                b -> { selectedDeity = deity; init(); }).bounds(left + 38, by, colW, 16).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Выбрать покровителя"), b -> {
            WorldsBeyondNetwork.chooseDeity(selectedDeity.id());
            onClose();
        }).bounds(left + Math.max(10, panelW - 190) / 2, top + panelH - 27, Math.min(190, panelW - 20), 20).build());
    }

    private interface LabelProvider { String label(int index); }
    private interface IndexAction { void run(int index); }
    private interface PageAction { void run(int page); }

    private void addPagedButtons(int count, int pageSize, int page, int x, int y, int w,
                                 int h, int step, LabelProvider labels, IndexAction action, PageAction pageAction) {
        int pages = Math.max(1, (count + pageSize - 1) / pageSize);
        int start = page * pageSize;
        for (int slot = 0; slot < pageSize && start + slot < count; slot++) {
            int index = start + slot;
            addRenderableWidget(Button.builder(Component.literal(labels.label(index)),
                b -> action.run(index)).bounds(x, y + slot * step, w, h).build());
        }
        if (pages > 1) {
            addRenderableWidget(Button.builder(Component.literal("‹"), b -> pageAction.run(Math.max(0, page - 1)))
                .bounds(x, y + pageSize * step, 30, 18).build());
            addRenderableWidget(Button.builder(Component.literal("›"), b -> pageAction.run(Math.min(pages - 1, page + 1)))
                .bounds(x + w - 30, y + pageSize * step, 30, 18).build());
        }
    }

    private void selectPantheon(DivineCatalog.Pantheon pantheon) {
        selectedPantheon = pantheon;
        theme = PantheonTheme.of(pantheon);
        selectedDeity = DivineCatalog.byPantheon(pantheon).get(0);
        pantheonPage = java.util.Arrays.asList(DivineCatalog.Pantheon.values()).indexOf(pantheon) / 6;
        deityPage = 0;
        init();
    }

    private static String pantheonName(DivineCatalog.Pantheon pantheon) {
        return switch (pantheon) {
            case GREEK -> "Греческий"; case NORSE -> "Скандинавский"; case EGYPTIAN -> "Египетский";
            case JAPANESE -> "Японский"; case SLAVIC -> "Славянский"; case CELTIC -> "Кельтский";
            case CHINESE -> "Китайский"; case HINDU -> "Индийский"; case AZTEC -> "Ацтекский";
            case MESOPOTAMIAN -> "Месопотамский"; case POLYNESIAN -> "Полинезийский";
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int panelW = Math.min(710, width - 16);
        int panelH = Math.min(290, height - 16);
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;
        g.fillGradient(0, 0, width, height, theme.backgroundTop(), theme.backgroundBottom());
        for (int i = 0; i < 7; i++) {
            int x = (i * 137 + 41) % Math.max(1, width);
            g.fill(x, 0, x + 2, height, theme.glow());
        }
        g.fill(left, top, left + panelW, top + panelH, PANEL);
        g.fill(left, top, left + panelW, top + 3, theme.accent());
        g.fill(left, top + panelH - 3, left + panelW, top + panelH, theme.accent());
        g.drawCenteredString(font, "ВЫБОР БОЖЕСТВЕННОГО ПОКРОВИТЕЛЯ", width / 2, top + 10, theme.title());
        g.drawCenteredString(font, pantheonName(selectedPantheon) + " • " + theme.subtitle(),
            width / 2, top + 25, theme.text());

        if (!compact) renderWideDetails(g, left, top, mouseX, mouseY);
        else renderCompactDetails(g, left, top, panelW, panelH, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderWideDetails(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        g.drawString(font, "ПАНТЕОНЫ", left + 12, top + 38, theme.accent());
        g.drawString(font, "БОЖЕСТВА", left + 166, top + 38, theme.accent());
        g.drawString(font, "3D-ПРЕДСТАВЛЕНИЕ", left + 366, top + 38, theme.accent());
        renderGodModel(g, left + 480, top + 184, 48, mouseX, mouseY);
        g.drawCenteredString(font, selectedDeity.name(), left + 585, top + 91, theme.title());
        g.drawCenteredString(font, "✦ " + theme.motif() + " ✦", left + 585, top + 108, theme.accent());
        g.drawString(font, "Благословение", left + 535, top + 137, theme.accent());
        drawWrapped(g, selectedDeity.blessingSummary(), left + 535, top + 150, 145, theme.text());
        g.drawString(font, "Божественный путь", left + 535, top + 204, theme.accent());
        drawWrapped(g, theme.pathDescription(), left + 535, top + 217, 145, theme.text());
    }

    private void renderCompactDetails(GuiGraphics g, int left, int top, int panelW, int panelH, int mouseX, int mouseY) {
        int y = top + 38;
        g.drawString(font, "ПАНТЕОНЫ  •  " + (pantheonPage + 1) + "/2", left + 12, y, theme.accent());
        g.drawString(font, "БОЖЕСТВА  •  " + (deityPage + 1), left + 12, y + 61, theme.accent());
        int detailsY = top + panelH - 59;
        g.fill(left + 8, detailsY - 5, left + panelW - 8, detailsY - 4, theme.border());
        g.drawString(font, selectedDeity.name(), left + 12, detailsY, theme.title());
        drawWrapped(g, selectedDeity.blessingSummary(), left + 12, detailsY + 11, panelW - 24, theme.text());
        g.drawString(font, theme.emblem() + "  " + theme.motif(), left + 12, detailsY + 24, theme.accent());
        int modelX = left + 38 + Math.max(40, (panelW - 80) / 2) + 70;
        renderGodModel(g, modelX, top + 205, 25, mouseX, mouseY);
    }

    /** Creates a client-only 3D display entity; it is never added to the world. */
    private void refreshGodPreview() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            godPreview = null;
            return;
        }
        ArmorStand stand = EntityType.ARMOR_STAND.create(level);
        if (stand == null) {
            godPreview = null;
            return;
        }
        stand.setNoBasePlate(true);
        stand.setShowArms(true);
        stand.setNoGravity(true);
        stand.setYRot(180.0F);
        stand.setYBodyRot(180.0F);
        stand.setYHeadRot(180.0F);

        int tier = switch (selectedPantheon) {
            case GREEK, EGYPTIAN, CHINESE -> 2;
            case NORSE, CELTIC, POLYNESIAN -> 1;
            case JAPANESE, SLAVIC, MESOPOTAMIAN -> 3;
            case HINDU, AZTEC -> 4;
        };
        tier = Math.min(5, tier + Math.floorMod(selectedDeity.id().hashCode(), 2));
        Item[] helmets = {Items.LEATHER_HELMET, Items.CHAINMAIL_HELMET, Items.GOLDEN_HELMET,
            Items.IRON_HELMET, Items.DIAMOND_HELMET, Items.NETHERITE_HELMET};
        Item[] chestplates = {Items.LEATHER_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.GOLDEN_CHESTPLATE,
            Items.IRON_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE};
        Item[] leggings = {Items.LEATHER_LEGGINGS, Items.CHAINMAIL_LEGGINGS, Items.GOLDEN_LEGGINGS,
            Items.IRON_LEGGINGS, Items.DIAMOND_LEGGINGS, Items.NETHERITE_LEGGINGS};
        Item[] boots = {Items.LEATHER_BOOTS, Items.CHAINMAIL_BOOTS, Items.GOLDEN_BOOTS,
            Items.IRON_BOOTS, Items.DIAMOND_BOOTS, Items.NETHERITE_BOOTS};
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmets[tier]));
        stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chestplates[tier]));
        stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(leggings[tier]));
        stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots[tier]));

        Item[] relics = {Items.TRIDENT, Items.IRON_SWORD, Items.GOLDEN_SWORD, Items.DIAMOND_SWORD,
            Items.IRON_AXE, Items.BOW, Items.CROSSBOW, Items.BLAZE_ROD, Items.SHIELD, Items.NETHERITE_SWORD};
        int relicIndex = Math.floorMod(selectedDeity.id().hashCode()
            + selectedPantheon.ordinal() * 7, relics.length);
        stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(relics[relicIndex]));
        if (selectedDeity.focus() == DivineCatalog.Focus.DEFENSE) {
            stand.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        } else if (selectedDeity.focus() == DivineCatalog.Focus.MAGIC) {
            stand.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.AMETHYST_SHARD));
        }
        godPreview = stand;
    }

    private void renderGodModel(GuiGraphics graphics, int centerX, int bottomY, int scale,
                                int mouseX, int mouseY) {
        if (godPreview == null || godPreview.level() != Minecraft.getInstance().level) {
            refreshGodPreview();
        }
        if (godPreview != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, centerX, bottomY, scale,
                (float) mouseX, (float) mouseY, godPreview);
        }
    }

    private void drawPantheonArchitecture(GuiGraphics g, int x, int y) {
        int a = theme.border(), b = theme.glow(), hi = theme.accent();
        g.fill(x + 35, y + 111, x + 267, y + 115, a);
        g.fill(x + 48, y + 115, x + 254, y + 119, hi);
        switch (selectedPantheon) {
            case GREEK -> { g.fill(x+58,y+27,x+67,y+108,a); g.fill(x+235,y+27,x+244,y+108,a); g.drawCenteredString(font,"△ OLYMPUS △",x+151,y+7,hi); }
            case NORSE -> { g.fill(x+48,y+31,x+52,y+104,a); g.fill(x+250,y+31,x+254,y+104,a); g.drawCenteredString(font,"ᚠ ᚢ ᚦ ᚨ ᚱ",x+151,y+8,hi); }
            case EGYPTIAN -> { for(int i=0;i<5;i++) g.fill(x+65+i*13,y+28+i*7,x+86+i*13,y+32+i*7,a); g.drawCenteredString(font,"☼ 𓂀 ☼",x+151,y+8,hi); }
            case JAPANESE -> { g.fill(x+49,y+23,x+253,y+28,a); g.fill(x+39,y+18,x+263,y+22,hi); g.drawCenteredString(font,"鳥居 • 桜 • 神",x+151,y+8,hi); }
            case SLAVIC -> { g.fill(x+147,y+18,x+155,y+108,a); g.drawCenteredString(font,"☀ ДРЕВО ЖИЗНИ ☀",x+151,y+8,hi); }
            case CELTIC -> { g.drawCenteredString(font,"✥ ✥ ✥ ✥ ✥",x+151,y+8,hi); for(int i=0;i<4;i++) g.fill(x+54+i*7,y+30+i*17,x+58+i*7,y+100,a); }
            case CHINESE -> { g.fill(x+49,y+25,x+253,y+30,hi); g.drawCenteredString(font,"龍 • 天宮 • 龍",x+151,y+8,hi); }
            case HINDU -> { g.drawCenteredString(font,"ॐ ◇ ॐ ◇ ॐ",x+151,y+8,hi); }
            case AZTEC -> { for(int i=0;i<5;i++) g.fill(x+78+i*10,y+28+i*7,x+224-i*10,y+32+i*7,a); g.drawCenteredString(font,"◉ СОЛНЕЧНЫЙ ХРАМ ◉",x+151,y+8,hi); }
            case MESOPOTAMIAN -> { for(int i=0;i<5;i++) g.fill(x+58+i*10,y+28+i*9,x+244-i*10,y+32+i*9,a); g.drawCenteredString(font,"𒀭 ВАВИЛОН 𒀭",x+151,y+8,hi); }
            case POLYNESIAN -> { for(int i=0;i<4;i++) g.fill(x+50,y+34+i*17,x+252,y+37+i*17,b); g.drawCenteredString(font,"≈ ОКЕАН ≈ ВУЛКАН ≈",x+151,y+8,hi); }
        }
        g.fill(x+25,y+14,x+31,y+20,a); g.fill(x+271,y+14,x+277,y+20,a);
    }

    private void drawWrapped(GuiGraphics g, String value, int x, int y, int maxWidth, int color) {
        StringBuilder line = new StringBuilder();
        for (String word : value.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (font.width(candidate) > maxWidth && line.length() > 0) {
                g.drawString(font, line.toString(), x, y, color); y += 11; line = new StringBuilder(word);
            } else line = new StringBuilder(candidate);
        }
        if (line.length() > 0) g.drawString(font, line.toString(), x, y, color);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }

    private record PantheonTheme(int backgroundTop, int backgroundBottom, int panel, int accent,
                                 int border, int glow, int title, int text, String subtitle,
                                 String emblem, String motif, String pathDescription) {
        static PantheonTheme of(DivineCatalog.Pantheon p) {
            return switch (p) {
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
