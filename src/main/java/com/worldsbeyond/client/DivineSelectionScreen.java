package com.worldsbeyond.client;

import com.worldsbeyond.core.DivineCatalog;
import com.worldsbeyond.core.DivineAbilityCatalog;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import com.worldsbeyond.core.WorldsBeyondItems;
import com.worldsbeyond.core.WorldsBeyond;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;


import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;
import java.util.Map;
import java.util.EnumMap;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

/** Responsive patron selection screen with a rotating signature artifact. The server validates and stores the final choice. */
public final class DivineSelectionScreen extends Screen {
    private static final int PAGE_SIZE = 6;
    /** Resource IDs are kept in the same order as DivineCatalog.Pantheon. */
    private static final String[] PANTHEONS = {
        "greek", "norse", "egyptian", "japanese", "slavic", "celtic",
        "chinese", "hindu", "aztec", "mesopotamian", "polynesian"
    };
    private static final Path FAVORITES_FILE = FMLPaths.CONFIGDIR.get()
        .resolve("worldsbeyond-divine-favorites.properties");
    private static final Set<String> FAVORITE_DEITIES = loadFavoriteDeities();
    private static final Map<String, String> DEITY_SEARCH_INDEX = buildDeitySearchIndex();
    private static final Map<String, net.minecraft.client.gui.components.Tooltip> DEITY_TOOLTIPS =
        buildDeityTooltips();

    private static Map<String, String> buildDeitySearchIndex() {
        Map<String, String> index = new java.util.HashMap<>();
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            DivineAbilityCatalog.Ability ability = DivineAbilityCatalog.byDeityId(deity.id());
            String abilityText = ability == null ? "" : ability.name() + " " + ability.description();
            String searchable = deity.name() + " " + deity.id().replace('_', ' ')
                + " " + deity.blessingSummary() + " " + abilityText
                + " " + pantheonName(deity.pantheon());
            index.put(deity.id(), searchable.toLowerCase(java.util.Locale.ROOT));
        }
        return Map.copyOf(index);
    }

    private static Map<String, net.minecraft.client.gui.components.Tooltip> buildDeityTooltips() {
        Map<String, net.minecraft.client.gui.components.Tooltip> index = new java.util.HashMap<>();
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            DivineAbilityCatalog.Ability ability = DivineAbilityCatalog.byDeityId(deity.id());
            String tooltip = pantheonName(deity.pantheon()) + " • "
                + focusName(deity.focus()) + " • " + deity.blessingSummary();
            if (ability != null) tooltip += " • " + ability.name() + ": " + ability.description();
            index.put(deity.id(), net.minecraft.client.gui.components.Tooltip.create(
                Component.literal(tooltip)));
        }
        return Map.copyOf(index);
    }
    private final Set<String> allowedDeityIds;
    private DivineCatalog.Pantheon selectedPantheon = DivineCatalog.Pantheon.GREEK;
    private DivineCatalog.Deity selectedDeity = DivineCatalog.byPantheon(DivineCatalog.Pantheon.GREEK).get(0);
    private PantheonTheme theme = PantheonTheme.of(DivineCatalog.Pantheon.GREEK);
    private int pantheonPage;
    private int deityPage;
    private boolean compact;
    private String deitySearch = "";
    private final List<Button> deityButtons = new ArrayList<>();
    private final List<Button> pantheonButtons = new ArrayList<>();
    private EditBox searchBox;
    private Button deityPreviousButton;
    private Button deityNextButton;
    private Button focusFilterButton;
    private Button favoritesFilterButton;
    private Button favoriteToggleButton;
    private Button abilityInfoButton;
    private DivineCatalog.Focus selectedFocusFilter;
    private boolean showFavoritesOnly;
    private int visibleDeityPageSize = PAGE_SIZE;
    private int selectedDeityIndex;
    private List<DivineCatalog.Deity> filteredDeityCache = List.of();
    private boolean deityCacheDirty = true;

    public DivineSelectionScreen() {
        this(null);
    }

    public DivineSelectionScreen(List<String> allowedDeityIds) {
        super(Component.literal("Выбор божественного покровителя"));
        this.allowedDeityIds = allowedDeityIds == null ? null : Set.copyOf(allowedDeityIds);
        DivineCatalog.Deity first = DivineCatalog.all().stream().filter(this::isAllowed)
            .findFirst().orElse(null);
        if (first != null) {
            selectedDeity = first;
            selectedPantheon = first.pantheon();
            theme = PantheonTheme.of(selectedPantheon);
            pantheonPage = java.util.Arrays.asList(DivineCatalog.Pantheon.values())
                .indexOf(selectedPantheon) / 6;
            selectedDeityIndex = DivineCatalog.all().indexOf(first);
        }
    }

    private boolean isAllowed(DivineCatalog.Deity deity) {
        return deity != null && (allowedDeityIds == null || allowedDeityIds.contains(deity.id()));
    }

    private void confirmSelection() {
        if (!isAllowed(selectedDeity)) return;
        WorldsBeyondNetwork.submitDeityChoice(selectedDeity.id());
        onClose();
    }

    @Override
    public void onClose() {
        AtlasSession.returnToAtlas();
    }

    @Override
    protected void init() {
        clearWidgets();
        deityButtons.clear();
        pantheonButtons.clear();
        searchBox = null;
        deityPreviousButton = null;
        deityNextButton = null;
        focusFilterButton = null;
        favoritesFilterButton = null;
        favoriteToggleButton = null;
        abilityInfoButton = null;
        compact = width < 720 || height < 360;
        int panelW = Math.min(710, width - 16);
        int panelH = Math.min(290, height - 16);
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;
        if (!compact) buildWide(left, top, panelW, panelH);
        else buildCompact(left, top, panelW, panelH);
    }

    private void buildWide(int left, int top, int panelW, int panelH) {
        visibleDeityPageSize = PAGE_SIZE;
        int listY = top + 120;
        DivineCatalog.Pantheon[] pantheons = DivineCatalog.Pantheon.values();
        addPagedButtons(pantheons.length, PAGE_SIZE, pantheonPage,
            left + 10, listY, 142, 20, 22,
            i -> pantheonName(pantheons[i]),
            i -> selectPantheon(pantheons[i]),
            page -> { pantheonPage = page; init(); });

        addSearchBox(left + 166, top + 54, 174, 18, PAGE_SIZE);
        addFocusFilterButton(left + 166, top + 76, 174, 18, PAGE_SIZE);
        addFavoritesFilterButton(left + 166, top + 98, 174, 18, PAGE_SIZE);
        addDeityButtons(visibleDeityPageSize, left + 166, listY, 174, 20, 22);
        addAbilityInfoButton(left + panelW - 52, top + 61, 18, 14);
        addFavoriteToggleButton(left + panelW - 30, top + 61, 18, 14);
        addDeityPageControls(left + 166, listY + 6 * 22 + 2, 174);

        addRenderableWidget(Button.builder(Component.literal("Выбрать покровителя"), b -> {
            confirmSelection();
        }).bounds(left + panelW - 200, top + panelH - 34, 190, 24)
            .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                "Принять покровительство: " + selectedDeity.name()
                + " • " + pantheonName(selectedPantheon))))
            .build());
        updateDeityButtons(visibleDeityPageSize);
    }

    private void buildCompact(int left, int top, int panelW, int panelH) {
        int colW = Math.max(40, (panelW - 76 - 4) / 2);
        int y = top + 43;
        int pCount = DivineCatalog.Pantheon.values().length;
        int pPages = (pCount + 5) / 6;
        addRenderableWidget(Button.builder(Component.literal("‹"), b -> {
            pantheonPage = Math.max(0, pantheonPage - 1); init();
        }).bounds(left + 10, y, 22, 18).build());
        addRenderableWidget(Button.builder(Component.literal("›"), b -> {
            pantheonPage = Math.min(pPages - 1, pantheonPage + 1); init();
        }).bounds(left + panelW - 32, y, 22, 18).build());

        int pStart = pantheonPage * 6;
        DivineCatalog.Pantheon[] pantheons = DivineCatalog.Pantheon.values();
        for (int slot = 0; slot < 6 && pStart + slot < pCount; slot++) {
            int index = pStart + slot;
            int x = left + 38 + (slot % 2) * (colW + 4);
            int by = y + (slot / 2) * 17;
            DivineCatalog.Pantheon p = pantheons[index];
            String label = font.plainSubstrByWidth(pantheonName(p),
                Math.max(24, colW - 22));
            PantheonTheme pantheonTheme = PantheonTheme.of(p);
            Button pantheonButton = Button.builder(Component.literal(label),
                b -> selectPantheon(p)).bounds(x, by, colW, 16)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                    pantheonTheme.subtitle() + " • " + pantheonTheme.pathDescription()
                    + " • " + DivineCatalog.byPantheon(p).size() + " божеств")))
                .build();
            pantheonButton.active = DivineCatalog.byPantheon(p).stream().anyMatch(this::isAllowed);
            pantheonButtons.add(pantheonButton);
            addRenderableWidget(pantheonButton);
        }

        int deityY = top + 120;
        int deityListY = top + 181;
        int confirmY = top + panelH - 27;
        int pageControlY = confirmY - 21;
        int listWidth = compactListWidth(panelW);
        int rightX = left + 38 + listWidth + 12;
        int rightWidth = Math.max(40, left + panelW - 10 - rightX);
        visibleDeityPageSize = Math.max(1,
            Math.min(3, (pageControlY - deityListY + 1) / 17));
        addSearchBox(left + 38, deityY, listWidth, 18, visibleDeityPageSize);
        addFocusFilterButton(left + 38, deityY + 20, listWidth, 18,
            visibleDeityPageSize);
        addFavoritesFilterButton(left + 38, deityY + 40, listWidth, 18,
            visibleDeityPageSize);
        addDeityButtons(visibleDeityPageSize, left + 38, deityListY,
            listWidth, 16, 17);
        addDeityPageControls(left + 38, pageControlY, listWidth);
        addFavoriteToggleButton(rightX + rightWidth - 58, top + 101, 26, 18);
        addAbilityInfoButton(rightX + rightWidth - 28, top + 101, 26, 18);

        addRenderableWidget(Button.builder(Component.literal("Выбрать покровителя"), b -> {
            confirmSelection();
        }).bounds(left + Math.max(10, panelW - 190) / 2, confirmY,
            Math.min(190, panelW - 20), 20)
            .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                "Принять покровительство: " + selectedDeity.name())))
            .build());
        updateDeityButtons(visibleDeityPageSize);
    }

    private void addSearchBox(int x, int y, int width, int height, int pageSize) {
        searchBox = new EditBox(font, x, y, width, height,
            Component.literal("Поиск божества"));
        searchBox.setMaxLength(40);
        searchBox.setHint(Component.literal("Имя, пантеон или способность"));
        searchBox.setValue(deitySearch);
        searchBox.setResponder(value -> {
            if (!deitySearch.equals(value)) {
                deitySearch = value;
                invalidateDeityCache();
                deityPage = 0;
                updateDeityButtons(pageSize);
            }
        });
        addRenderableWidget(searchBox);
    }

    private void addFocusFilterButton(int x, int y, int width, int height, int pageSize) {
        focusFilterButton = Button.builder(
            Component.literal("Направление: " + focusFilterLabel()), button -> {
                DivineCatalog.Focus[] focuses = DivineCatalog.Focus.values();
                if (selectedFocusFilter == null) {
                    selectedFocusFilter = focuses[0];
                } else {
                    int next = selectedFocusFilter.ordinal() + 1;
                    selectedFocusFilter = next >= focuses.length ? null : focuses[next];
                }
                deityPage = 0;
                invalidateDeityCache();
                updateDeityButtons(pageSize);
                focusFilterButton.setMessage(Component.literal("Направление: " + focusFilterLabel()));
            }).bounds(x, y, width, height).build();
        addRenderableWidget(focusFilterButton);
    }

    private String focusFilterLabel() {
        return selectedFocusFilter == null ? "Все специализации" : focusName(selectedFocusFilter);
    }

    private void addFavoritesFilterButton(int x, int y, int width, int height, int pageSize) {
        favoritesFilterButton = Button.builder(
            Component.literal(favoritesFilterLabel()), button -> {
                showFavoritesOnly = !showFavoritesOnly;
                deityPage = 0;
                invalidateDeityCache();
                updateDeityButtons(pageSize);
                favoritesFilterButton.setMessage(Component.literal(favoritesFilterLabel()));
            }).bounds(x, y, width, height).build();
        addRenderableWidget(favoritesFilterButton);
    }

    private String favoritesFilterLabel() {
        return showFavoritesOnly ? "★ Только избранные" : "☆ Все боги";
    }

    private void addFavoriteToggleButton(int x, int y, int width, int height) {
        favoriteToggleButton = Button.builder(
            Component.literal(isFavorite(selectedDeity) ? "★" : "☆"),
            button -> toggleFavorite(selectedDeity))
            .bounds(x, y, width, height).build();
        addRenderableWidget(favoriteToggleButton);
    }

    private void addAbilityInfoButton(int x, int y, int width, int height) {
        abilityInfoButton = Button.builder(Component.literal("?"), button ->
            Minecraft.getInstance().setScreen(new DivineAbilityInfoScreen(this, selectedDeity)))
            .bounds(x, y, width, height)
            .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.literal("Посмотреть активную способность этого бога")))
            .build();
        addRenderableWidget(abilityInfoButton);
    }


    private boolean isFavorite(DivineCatalog.Deity deity) {
        return FAVORITE_DEITIES.contains(deity.id());
    }

    private void toggleFavorite(DivineCatalog.Deity deity) {
        if (!FAVORITE_DEITIES.add(deity.id())) FAVORITE_DEITIES.remove(deity.id());
        invalidateDeityCache();
        saveFavoriteDeities();
        if (favoriteToggleButton != null) {
            favoriteToggleButton.setMessage(Component.literal(isFavorite(deity) ? "★" : "☆"));        }
        updateDeityButtons(visibleDeityPageSize);
    }

    private static Set<String> loadFavoriteDeities() {
        Set<String> favorites = new LinkedHashSet<>();
        if (!Files.isRegularFile(FAVORITES_FILE)) return favorites;
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(FAVORITES_FILE)) {
            properties.load(reader);
            for (String id : properties.getProperty("deities", "").split(",")) {
                String candidate = id.trim();
                if (!candidate.isEmpty() && DivineCatalog.byId(candidate) != null) {
                    favorites.add(candidate);
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // A damaged or read-only local preferences file must not block deity selection.
        }
        return favorites;
    }

    private static void saveFavoriteDeities() {
        Properties properties = new Properties();
        properties.setProperty("deities",
            String.join(",", FAVORITE_DEITIES.stream().sorted().toList()));
        try {
            Files.createDirectories(FAVORITES_FILE.getParent());
            try (var writer = Files.newBufferedWriter(FAVORITES_FILE)) {
                properties.store(writer, "Worlds Beyond favourite divine patrons");
            }
        } catch (IOException | RuntimeException ignored) {
            // The screen remains usable when the config directory cannot be written.
        }
    }

    private void addDeityButtons(int count, int x, int y, int width, int height, int step) {
        for (int slot = 0; slot < count; slot++) {
            final int buttonIndex = slot;
            Button button = Button.builder(Component.empty(), b -> {
                List<DivineCatalog.Deity> entries = filteredDeities();
                int index = deityPage * visibleDeityPageSize + buttonIndex;
                if (index >= 0 && index < entries.size()) selectDeity(entries.get(index));
            }).bounds(x, y + slot * step, width, height).build();
            deityButtons.add(button);
            addRenderableWidget(button);
        }
    }

    private void addDeityPageControls(int x, int y, int width) {
        deityPreviousButton = Button.builder(Component.literal("‹"), b -> {
            deityPage = Math.max(0, deityPage - 1);
            updateDeityButtons(visibleDeityPageSize);
        }).bounds(x, y, 28, 18).build();
        deityNextButton = Button.builder(Component.literal("›"), b -> {
            List<DivineCatalog.Deity> entries = filteredDeities();
            int pageSize = visibleDeityPageSize;
            int pages = Math.max(1, (entries.size() + pageSize - 1) / pageSize);
            deityPage = Math.min(pages - 1, deityPage + 1);
            updateDeityButtons(pageSize);
        }).bounds(x + Math.max(0, width - 28), y, 28, 18).build();
        addRenderableWidget(deityPreviousButton);
        addRenderableWidget(deityNextButton);
    }

    private void invalidateDeityCache() {
        deityCacheDirty = true;
    }

    private List<DivineCatalog.Deity> filteredDeities() {
        if (!deityCacheDirty) return filteredDeityCache;
        String query = deitySearch.trim().toLowerCase(java.util.Locale.ROOT);
        java.util.stream.Stream<DivineCatalog.Deity> candidates = query.isEmpty()
            ? DivineCatalog.byPantheon(selectedPantheon).stream()
            : DivineCatalog.all().stream();
        if (showFavoritesOnly) {
            candidates = DivineCatalog.all().stream();
        }
        filteredDeityCache = candidates
            .filter(this::isAllowed)
            .filter(deity -> !showFavoritesOnly || FAVORITE_DEITIES.contains(deity.id()))
            .filter(deity -> selectedFocusFilter == null || deity.focus() == selectedFocusFilter)
            .filter(deity -> query.isEmpty()
                || DEITY_SEARCH_INDEX.getOrDefault(deity.id(), "").contains(query))
            .toList();
        deityCacheDirty = false;
        return filteredDeityCache;
    }

    private void updateDeityButtons(int pageSize) {
        List<DivineCatalog.Deity> entries = filteredDeities();
        int pages = Math.max(1, (entries.size() + pageSize - 1) / pageSize);
        deityPage = Math.max(0, Math.min(deityPage, pages - 1));
        int start = deityPage * pageSize;
        for (int slot = 0; slot < deityButtons.size(); slot++) {
            Button button = deityButtons.get(slot);
            int index = start + slot;
            if (index < entries.size()) {
                DivineCatalog.Deity deity = entries.get(index);
                String marker = deity.id().equals(selectedDeity.id()) ? "▶ " : "";
                String star = FAVORITE_DEITIES.contains(deity.id()) ? "★ " : "";
                String inset = button.getWidth() >= 130 ? "   " : " ";
                button.setMessage(Component.literal(inset + focusGlyph(deity.focus()) + " " + marker
                    + star + deity.name() + " · " + focusShortName(deity.focus())));
                button.setTooltip(DEITY_TOOLTIPS.get(deity.id()));
                button.visible = true;
                button.active = true;
            } else {
                button.visible = false;
                button.active = false;
            }
        }
        boolean multiplePages = pages > 1;
        if (deityPreviousButton != null) {
            deityPreviousButton.visible = multiplePages;
            deityPreviousButton.active = deityPage > 0;
        }
        if (deityNextButton != null) {
            deityNextButton.visible = multiplePages;
            deityNextButton.active = deityPage < pages - 1;
        }
    }

    private void selectDeity(DivineCatalog.Deity deity) {
        selectedDeity = deity;
        selectedDeityIndex = DivineCatalog.all().indexOf(deity);
        invalidateDeityCache();
        selectedPantheon = deity.pantheon();
        theme = PantheonTheme.of(selectedPantheon);
        pantheonPage = java.util.Arrays.asList(DivineCatalog.Pantheon.values())
            .indexOf(selectedPantheon) / 6;
        init();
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
            DivineCatalog.Pantheon pantheon = DivineCatalog.Pantheon.values()[index];
            PantheonTheme pantheonTheme = PantheonTheme.of(pantheon);
            Button pantheonButton = Button.builder(Component.literal(labels.label(index)),
                b -> action.run(index)).bounds(x, y + slot * step, w, h)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                    pantheonTheme.subtitle() + " • " + pantheonTheme.pathDescription()
                    + " • " + DivineCatalog.byPantheon(pantheon).size() + " божеств"))).build();
            pantheonButton.active = DivineCatalog.byPantheon(pantheon).stream().anyMatch(this::isAllowed);
            pantheonButtons.add(pantheonButton);
            addRenderableWidget(pantheonButton);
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
        selectedDeity = DivineCatalog.byPantheon(pantheon).stream()
            .filter(this::isAllowed).findFirst().orElse(selectedDeity);
        selectedDeityIndex = DivineCatalog.all().indexOf(selectedDeity);
        invalidateDeityCache();
        pantheonPage = java.util.Arrays.asList(DivineCatalog.Pantheon.values()).indexOf(pantheon) / 6;
        deityPage = 0;
        deitySearch = "";
        init();
    }

    private static String focusGlyph(DivineCatalog.Focus focus) {
        return switch (focus) {
            case COMBAT -> "⚔";
            case MAGIC -> "✧";
            case DEFENSE -> "◇";
            case RECOVERY -> "♥";
            case EXPLORATION -> "⌖";
            case ELEMENTAL -> "♨";
            case BALANCED -> "◈";
        };
    }

    private static String focusShortName(DivineCatalog.Focus focus) {
        return switch (focus) {
            case COMBAT -> "БОЙ";
            case MAGIC -> "МАГ";
            case DEFENSE -> "ЗАЩ";
            case RECOVERY -> "ЛЕЧ";
            case EXPLORATION -> "ИСС";
            case ELEMENTAL -> "СТИХ";
            case BALANCED -> "БАЛ";
        };
    }

    private static String focusName(DivineCatalog.Focus focus) {
        return switch (focus) {
            case COMBAT -> "Бой";
            case MAGIC -> "Магия";
            case DEFENSE -> "Защита";
            case RECOVERY -> "Восстановление";
            case EXPLORATION -> "Исследование";
            case ELEMENTAL -> "Стихии";
            case BALANCED -> "Равновесие";
        };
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
        long visualTick = System.currentTimeMillis() / 180L;
        for (int i = 0; i < 34; i++) {
            int sx = Math.floorMod(i * 97 + 31, Math.max(1, width));
            int sy = Math.floorMod(i * 53 + 17, Math.max(1, height));
            int pulse = (int) (Math.sin((visualTick + i * 7L) * 0.12D) * 2.0D);
            int size = i % 7 == 0 ? 3 : 1;
            g.fill(sx, sy, sx + size, sy + size, i % 3 == 0 ? theme.glow() : 0x557F9BB8);
            if (pulse > 0 && i % 4 == 0) {
                g.fill(sx - 2, sy, sx + size + 2, sy + 1, theme.accent());
                g.fill(sx, sy - 2, sx + 1, sy + 3, theme.accent());
            }
        }
        g.fill(left, top, left + panelW, top + panelH, theme.panel());
        drawPantheonFrame(g, left, top, panelW, panelH);
        g.fill(left + 3, top + 3, left + panelW - 3, top + 5, theme.accent());
        g.fill(left + 3, top + panelH - 5, left + panelW - 3, top + panelH - 3, theme.accent());
        g.drawCenteredString(font, "ВЫБОР БОЖЕСТВЕННОГО ПОКРОВИТЕЛЯ", width / 2, top + 10, theme.title());
        int deityIndex = selectedDeityIndex + 1;
        String roster = "ПОКРОВИТЕЛЬ " + deityIndex + "/"
            + DivineCatalog.all().size() + " • " + pantheonName(selectedPantheon);
        g.drawCenteredString(font, compact ? roster : roster + " • " + theme.subtitle(),
            width / 2, top + 25, theme.text());
        if (!compact) renderWideDetails(g, left, top, panelW, mouseX, mouseY);
        else renderCompactDetails(g, left, top, panelW, panelH, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
        renderPantheonButtonSeals(g);
        renderDeityButtonSeals(g);
        renderSelectionBorders(g);
    }

    /** Paint each pantheon button with its own emblem and color, including compact mode. */
    private void renderPantheonButtonSeals(GuiGraphics g) {
        int pageSize = compact ? 6 : PAGE_SIZE;
        DivineCatalog.Pantheon[] pantheons = DivineCatalog.Pantheon.values();
        int start = pantheonPage * pageSize;
        for (int i = 0; i < pantheonButtons.size() && start + i < pantheons.length; i++) {
            Button button = pantheonButtons.get(i);
            if (!button.visible) continue;
            DivineCatalog.Pantheon pantheon = pantheons[start + i];
            PantheonTheme pantheonTheme = PantheonTheme.of(pantheon);
            int iconSize = compact ? 14 : 18;
            int x = button.getX() + 4;
            int y = button.getY() + (button.getHeight() - iconSize) / 2;
            boolean selected = pantheon == selectedPantheon;
            g.fill(x - 2, y - 2, x + iconSize + 2, y + iconSize + 2,
                selected ? 0xAA4A3710 : 0xAA111923);
            g.blit(pantheonSigilTexture(pantheon), x, y,
                0.0F, 0.0F, iconSize, iconSize, 64, 64);
            if (selected) {
                // Warm selection wash mirrors the gold frame used by the full-size panel.
                g.fill(x - 2, y - 2, x + iconSize + 2, y + iconSize + 2, 0x33FFD700);
                g.fill(x - 2, y - 2, x + iconSize + 2, y - 1, 0xFFFFD700);
                g.fill(x - 2, y + iconSize + 1, x + iconSize + 2, y + iconSize + 2, 0xFFFFD700);
            } else {
                g.fill(x - 2, y - 2, x + iconSize + 2, y - 1, pantheonTheme.border());
                g.fill(x - 2, y + iconSize + 1, x + iconSize + 2, y + iconSize + 2, pantheonTheme.border());
            }
            int count = DivineCatalog.byPantheon(pantheon).size();
            int barWidth = Math.min(20, count * 2);
            g.fill(button.getX() + 5, button.getY() + button.getHeight() - 2,
                button.getX() + 5 + barWidth, button.getY() + button.getHeight() - 1,
                pantheonTheme.accent());
        }
    }

    /** Draw the 65 independent deity sigils in the roster. */
    private void renderDeityButtonSeals(GuiGraphics g) {
        List<DivineCatalog.Deity> entries = filteredDeities();
        int start = deityPage * visibleDeityPageSize;
        for (int i = 0; i < deityButtons.size(); i++) {
            Button button = deityButtons.get(i);
            int index = start + i;
            if (!button.visible || index >= entries.size()) continue;
            DivineCatalog.Deity deity = entries.get(index);
            int size = Math.min(button.getWidth() < 130 ? 11 : 14, button.getHeight() - 2);
            if (size < 9) continue;
            int x = button.getX() + 3;
            int y = button.getY() + (button.getHeight() - size) / 2;
            boolean selected = deity.id().equals(selectedDeity.id());
            PantheonTheme deityTheme = PantheonTheme.of(deity.pantheon());
            g.fill(x - 1, y - 1, x + size + 1, y + size + 1,
                selected ? 0xCC4A3710 : 0xAA111923);
            g.blit(deitySigilTexture(deity.id()), x, y,
                0.0F, 0.0F, size, size, 64, 64);
            int rail = selected ? 0xFFFFD36A : deityTheme.border();
            g.fill(x - 1, y - 1, x + size + 1, y, rail);
            g.fill(x - 1, y + size, x + size + 1, y + size + 1, rail);
            if (selected) {
                g.fill(x - 1, y, x, y + size, rail);
                g.fill(x + size, y, x + size + 1, y + size, rail);
            }
        }
    }

    /** Draw crisp pantheon-colored rails over the selected vanilla buttons. */
    private void renderSelectionBorders(GuiGraphics g) {
        int pantheonPageSize = compact ? 6 : PAGE_SIZE;
        int selectedPantheonSlot = selectedPantheon.ordinal() - pantheonPage * pantheonPageSize;
        if (selectedPantheonSlot >= 0 && selectedPantheonSlot < pantheonButtons.size()) {
            drawSelectionBorder(g, pantheonButtons.get(selectedPantheonSlot), theme.accent());
        }
        List<DivineCatalog.Deity> entries = filteredDeities();
        int selectedIndex = entries.indexOf(selectedDeity);
        int selectedSlot = selectedIndex - deityPage * visibleDeityPageSize;
        if (selectedSlot >= 0 && selectedSlot < deityButtons.size()) {
            Button selected = deityButtons.get(selectedSlot);
            if (selected.visible) drawSelectionBorder(g, selected, theme.accent());
        }
    }

    private void drawSelectionBorder(GuiGraphics g, Button button, int color) {
        int x = button.getX() - 1;
        int y = button.getY() - 1;
        int right = button.getX() + button.getWidth() + 1;
        int bottom = button.getY() + button.getHeight() + 1;
        g.fill(x, y, right, y + 1, color);
        g.fill(x, bottom - 1, right, bottom, color);
        g.fill(x, y, x + 1, bottom, color);
        g.fill(right - 1, y, right, bottom, color);
        g.fill(x + 2, y + 2, x + 4, y + 4, color);
        g.fill(right - 4, y + 2, right - 2, y + 4, color);
        g.fill(x + 2, bottom - 4, x + 4, bottom - 2, color);
        g.fill(right - 4, bottom - 4, right - 2, bottom - 2, color);
    }

    private void renderWideDetails(GuiGraphics g, int left, int top, int panelW, int mouseX, int mouseY) {
        // Three softly separated work areas: pantheons, deity list and selected patron.
        g.fill(left + 8, top + 34, left + 155, top + 265, 0x55101622);
        g.fill(left + 160, top + 34, left + 348, top + 265, 0x55101622);
        g.fill(left + 352, top + 34, left + panelW - 8, top + 265, 0x44101622);
        g.fill(left + 8, top + 34, left + 155, top + 36, theme.border());
        g.fill(left + 160, top + 34, left + 348, top + 36, theme.border());
        g.fill(left + 352, top + 34, left + panelW - 8, top + 36, theme.border());

        // Persistent selection rails make the current pantheon and deity obvious.
        int selectedPantheonIndex = selectedPantheon.ordinal();
        int pantheonStart = pantheonPage * PAGE_SIZE;
        if (selectedPantheonIndex >= pantheonStart && selectedPantheonIndex < pantheonStart + PAGE_SIZE) {
            int row = selectedPantheonIndex - pantheonStart;
            int y = top + 120 + row * 22;
            g.fill(left + 9, y - 1, left + 154, y + 20, 0x553F2910);
            g.fill(left + 9, y - 1, left + 12, y + 20, theme.accent());
        }

        List<DivineCatalog.Deity> visible = filteredDeities();
        int chosenIndex = visible.indexOf(selectedDeity);
        if (chosenIndex >= deityPage * PAGE_SIZE && chosenIndex < (deityPage + 1) * PAGE_SIZE) {
            int y = top + 120 + (chosenIndex - deityPage * PAGE_SIZE) * 22;
            g.fill(left + 161, y - 1, left + 347, y + 20, 0x553F2910);
            g.fill(left + 161, y - 1, left + 164, y + 20, theme.accent());
        }

        g.drawString(font, "ПАНТЕОНЫ", left + 12, top + 38, theme.accent());
        g.drawString(font, "БОЖЕСТВА • " + visible.size(), left + 166, top + 38, theme.accent());
        g.drawString(font, deitySearch.isBlank() ? "ПРЕДМЕТ ПОКРОВИТЕЛЯ" : "ПОИСК ПО ВСЕМ ПАНТЕОНАМ",
            left + 366, top + 38, theme.accent());
        if (visible.isEmpty()) {
            String emptyTitle = showFavoritesOnly ? "Нет избранных богов" : "Божества не найдены";
            g.drawCenteredString(font, emptyTitle, left + 253, top + 116, theme.text());
            g.drawCenteredString(font, "Измени фильтры или отметь бога звездой", left + 253, top + 130, theme.text());
        }
        // Separate portrait and information cards give the selected patron a clear hierarchy.
        int portraitX = left + 354;
        int portraitY = top + 54;
        g.fill(portraitX + 3, portraitY + 4, portraitX + 168, portraitY + 205, 0x77000000);
        g.fill(portraitX, portraitY, portraitX + 168, portraitY + 201, 0xB8141A27);
        // Generated 11-pantheon artwork sits behind the selected deity's aura and relic.
        g.blit(pantheonPanelTexture(), portraitX, portraitY, 0, 0, 168, 126, 320, 240);
        g.fill(portraitX, portraitY, portraitX + 168, portraitY + 2, theme.border());
        g.fill(portraitX, portraitY + 199, portraitX + 168, portraitY + 201, theme.border());
        g.fill(portraitX + 5, portraitY + 5, portraitX + 163, portraitY + 6, theme.accent());
        drawPantheonArchitecture(g, left + 350, top + 47);
        int deityCenterX = left + 438;
        renderGodAura(g, deityCenterX, top + 148);
        g.blit(deitySigilTexture(selectedDeity.id()), deityCenterX - 13, top + 108,
            0.0F, 0.0F, 26, 26, 64, 64);
        renderGodModel(g, deityCenterX, top + 222, 72, mouseX, mouseY);
        g.drawCenteredString(font, theme.emblem() + "  " + selectedDeity.name() + "  " + theme.emblem(),
            deityCenterX, top + 73, theme.title());
        g.drawCenteredString(font, "РЕЛИКВИЯ • ЗНАК ПОКРОВИТЕЛЯ",
            deityCenterX, top + 247, theme.accent());
        int infoX = left + 529;
        g.fill(infoX - 7, top + 59, left + panelW - 10, top + 258, 0xAA101622);
        g.fill(infoX - 7, top + 59, left + panelW - 10, top + 61, theme.border());
        g.fill(infoX - 7, top + 256, left + panelW - 10, top + 258, theme.border());
        g.fill(infoX - 7, top + 59, infoX - 5, top + 258, theme.border());
        g.fill(left + panelW - 11, top + 59, left + panelW - 10, top + 258, theme.border());
        g.drawCenteredString(font,
            font.plainSubstrByWidth(selectedDeity.name(), 150),
            infoX + 76, top + 76, theme.title());
        g.drawCenteredString(font, "✦ " + theme.motif() + " ✦",
            infoX + 76, top + 93, theme.accent());
        g.fill(infoX + 27, top + 101, infoX + 125, top + 102, theme.glow());
        g.drawString(font, "СПЕЦИАЛИЗАЦИЯ", infoX, top + 109, theme.accent());
        g.drawString(font, focusName(selectedDeity.focus()),
            infoX, top + 119, theme.title());
        g.drawString(font, "БЛАГОСЛОВЕНИЕ", infoX, top + 127, theme.accent());
        drawWrappedLimited(g, selectedDeity.blessingSummary(),
            infoX, top + 139, 158, 2, theme.text());
        int pantheonBadgeY = top + 153;
        String pantheonBadge = theme.emblem() + "  " + DivineCatalog.byPantheon(selectedPantheon).size()
            + " БОЖЕСТВ • " + theme.motif();
        g.fill(infoX, pantheonBadgeY, infoX + 154, pantheonBadgeY + 10, 0x66313D50);
        g.drawCenteredString(font, font.plainSubstrByWidth(pantheonBadge, 148),
            infoX + 77, pantheonBadgeY + 1, theme.accent());
        DivineAbilityCatalog.Ability ability =
            DivineAbilityCatalog.byDeityId(selectedDeity.id());
        if (ability != null) {
            g.drawString(font, "АКТИВНАЯ СПОСОБНОСТЬ", infoX, top + 165, theme.accent());
            drawWrappedLimited(g, ability.name(), infoX, top + 177, 158, 2, theme.title());
            drawWrappedLimited(g, ability.description(), infoX, top + 199, 158, 3, theme.text());
            int statY = top + 235;
            int statLeftW = 91;
            g.fill(infoX, statY, infoX + statLeftW, statY + 16, 0x88402F1E);
            g.fill(infoX + statLeftW + 4, statY, infoX + 154, statY + 16, 0x66313D50);
            String target = ability.hostileEffect() == null ? "НА СЕБЕ"
                : "РАДИУС " + String.format(java.util.Locale.ROOT, "%.1f", ability.radius());
            g.drawCenteredString(font, target, infoX + statLeftW / 2, statY + 4, theme.title());
            g.drawCenteredString(font, "CD " + (ability.cooldownTicks() / 20) + "с",
                infoX + statLeftW + 4 + (154 - statLeftW - 4) / 2, statY + 4, theme.text());
        }

    }

    private int compactListWidth(int panelW) {
        // Keep deity labels readable while reserving a real, independent details column.
        return Math.max(96, Math.min(280, (panelW - 124) / 2));
    }

    private void renderCompactDetails(GuiGraphics g, int left, int top, int panelW, int panelH, int mouseX, int mouseY) {
        g.drawString(font, "ПАНТЕОНЫ  •  " + (pantheonPage + 1) + "/2",
            left + 12, top + 38, theme.accent());

        // The left column contains only search, filters and the deity roster.
        // The right column is a separate patron card; neither area paints over the other.
        int listWidth = compactListWidth(panelW);
        int cardX = left + 38 + listWidth + 12;
        List<DivineCatalog.Deity> visible = filteredDeities();
        g.fill(left + 30, top + 108, left + 42 + listWidth, top + panelH - 38, 0x44101622);
        g.fill(left + 30, top + 108, left + 42 + listWidth, top + 110, theme.border());
        g.fill(cardX - 7, top + 116, cardX - 6, top + panelH - 38, theme.border());
        g.drawString(font, "БОЖЕСТВА  •  " + visible.size(),
            left + 38, top + 111, theme.accent());
        int cardRight = left + panelW - 10;
        int cardTop = top + 120;
        int cardBottom = Math.max(cardTop + 34, top + panelH - 38);
        int cardWidth = Math.max(40, cardRight - cardX);
        int cardHeight = cardBottom - cardTop;
        g.fill(cardX, cardTop, cardRight, cardBottom, 0xCC101622);
        g.fill(cardX, cardTop, cardRight, cardTop + 2, theme.border());
        g.fill(cardX, cardBottom - 2, cardRight, cardBottom, theme.border());
        g.fill(cardX, cardTop, cardX + 2, cardBottom, theme.accent());
        g.fill(cardRight - 2, cardTop, cardRight, cardBottom, theme.border());
        g.drawString(font, font.plainSubstrByWidth("ВЫБРАННЫЙ ПОКРОВИТЕЛЬ", cardWidth - 18),
            cardX + 9, cardTop + 8, theme.accent());

        int artWidth = cardWidth >= 220 && cardHeight >= 112 ? 102 : 0;
        int textWidth = Math.max(64, cardWidth - 18 - artWidth);
        String selectedName = (isFavorite(selectedDeity) ? "★ " : "") + selectedDeity.name();
        g.drawString(font, font.plainSubstrByWidth(selectedName, textWidth),
            cardX + 9, cardTop + 21, theme.title());
        g.drawString(font, font.plainSubstrByWidth(
                "НАПРАВЛЕНИЕ: " + focusShortName(selectedDeity.focus()), textWidth),
            cardX + 9, cardTop + 34, theme.accent());

        DivineAbilityCatalog.Ability ability = DivineAbilityCatalog.byDeityId(selectedDeity.id());
        if (cardHeight >= 62) {
            g.drawString(font, font.plainSubstrByWidth("БЛАГОСЛОВЕНИЕ", textWidth),
                cardX + 9, cardTop + 47, theme.accent());
            drawWrappedLimited(g, selectedDeity.blessingSummary(),
                cardX + 9, cardTop + 58, textWidth, 1, theme.text());
        }

        if (ability != null && cardHeight >= 83) {
            g.drawString(font, font.plainSubstrByWidth("АКТИВНАЯ СПОСОБНОСТЬ", textWidth),
                cardX + 9, cardTop + 73, theme.accent());
            g.drawString(font, font.plainSubstrByWidth(ability.name(), textWidth),
                cardX + 9, cardTop + 85, theme.title());
            int descriptionLines = cardHeight >= 118 ? 2 : 1;
            drawWrappedLimited(g, ability.description(), cardX + 9,
                cardTop + 97, textWidth, descriptionLines, theme.text());
        } else if (ability == null && cardHeight >= 83) {
            g.drawString(font, font.plainSubstrByWidth("СПОСОБНОСТЬ НЕ НАЗНАЧЕНА", textWidth),
                cardX + 9, cardTop + 76, theme.text());
        }

        if (artWidth > 0) {
            int artX = cardRight - 52;
            int auraY = cardTop + Math.min(70, cardHeight - 62);
            g.blit(pantheonPanelTexture(), artX - 42, auraY - 30,
                0, 0, 84, 63, 320, 240);
            renderGodAura(g, artX, auraY);
            g.blit(deitySigilTexture(selectedDeity.id()), artX - 9, auraY - 30,
                0.0F, 0.0F, 18, 18, 64, 64);
            renderGodModel(g, artX, auraY + 30, 25, mouseX, mouseY);
        }

        if (cardHeight >= 112 && ability != null) {
            String target = ability.hostileEffect() == null ? "НА СЕБЕ"
                : "РАДИУС " + String.format(java.util.Locale.ROOT, "%.1f", ability.radius());
            g.drawString(font, target + "  •  ПЕРЕЗАРЯДКА "
                + (ability.cooldownTicks() / 20) + "с",
                cardX + 9, cardBottom - 14, theme.accent());
        } else if (cardHeight >= 94) {
            g.drawString(font, theme.emblem() + "  " + theme.motif(),
                cardX + 9, cardBottom - 14, theme.accent());
        }

        if (visible.isEmpty()) {
            g.drawCenteredString(font, showFavoritesOnly ? "Нет избранных богов" : "Боги не найдены",
                left + 38 + listWidth / 2, top + 173, theme.text());
        }
    }

    /** Pantheon palette and deity-specific relics identify each patron. */
    private record DeityLook(int primaryColor, int secondaryColor, Item headgear,
                             Item relic, Item offhand) {
        static DeityLook forDeity(String id, DivineCatalog.Pantheon pantheon) {
            int hash = id.hashCode();
            int[][] palettes = {
                {0xC99A42,0x263B68}, {0x526D82,0x172A3C}, {0xD5A13B,0x6B3E1F},
                {0xA83D50,0x351B35}, {0xA66A32,0x254A32}, {0x567D55,0x263E34},
                {0xC34B35,0xE2B85A}, {0x6E45A0,0xD6A74A}, {0x277A70,0xC68A35},
                {0x4C6B9A,0xB68B50}, {0x277F88,0xB75A37}
            };
            int[] palette = palettes[pantheon.ordinal()];
            int shift = Math.floorMod(hash, 5) * 0x050303;
            int primary = tint(palette[0], shift);
            int secondary = palette[1];
            // Every deity receives a recognizable signature piece instead of a generic helmet.
            Item head = switch (id) {
                case "zeus" -> Items.GOLDEN_HELMET;
                case "athena" -> Items.IRON_HELMET;
                case "ares" -> Items.IRON_HELMET;
                case "poseidon", "tangaroa", "sobek" -> Items.TURTLE_HELMET;
                case "apollo", "ra", "amaterasu", "shamash", "baldr" -> Items.GOLDEN_HELMET;
                case "hephaestus", "svarog" -> Items.NETHERITE_HELMET;
                case "hermes", "loki", "inari", "fuujin", "stribog" -> Items.CHAINMAIL_HELMET;
                case "hades", "hel", "tezcatlipoca", "mara" -> Items.WITHER_SKELETON_SKULL;
                case "odin" -> Items.CARVED_PUMPKIN;
                case "thor", "perun", "raijin" -> Items.IRON_HELMET;
                case "freya", "isis", "mokosh", "durga", "hathor" -> Items.GOLDEN_HELMET;
                case "tyr", "heimdall", "dagda", "lugh" -> Items.IRON_HELMET;
                case "cernunnos" -> Items.LEATHER_HELMET;
                case "anubis" -> Items.WITHER_SKELETON_SKULL;
                case "horus" -> Items.GOLDEN_HELMET;
                case "set" -> Items.NETHERITE_HELMET;
                case "thoth", "enki", "jade_emperor" -> Items.GOLDEN_HELMET;
                case "susanoo", "izanagi", "izanami", "tsukuyomi" -> Items.IRON_HELMET;
                case "nezha", "sun_wukong" -> Items.GOLDEN_HELMET;
                case "dragon_king", "quetzalcoatl" -> Items.DRAGON_HEAD;
                case "ganesha" -> Items.PIGLIN_HEAD;                case "shiva", "vishnu", "marduk" -> Items.GOLDEN_HELMET;
                case "huitzilopochtli" -> Items.GOLDEN_HELMET;
                case "tlaloc" -> Items.TURTLE_HELMET;
                case "maui", "pele", "tane" -> Items.LEATHER_HELMET;
                case "ishtar" -> Items.GOLDEN_HELMET;
                default -> Items.GOLDEN_HELMET;
            };
            // Signature relics: the held item communicates the deity's domain at a glance.
            Item relic = switch (id) {
                case "zeus", "thor", "perun", "raijin", "set" -> Items.LIGHTNING_ROD;
                case "poseidon", "tangaroa", "dragon_king", "sobek" -> Items.TRIDENT;
                case "athena", "tyr", "heimdall", "marduk" -> Items.SHIELD;
                case "ares", "huitzilopochtli", "svarog" -> Items.IRON_AXE;
                case "odin", "thoth", "enki", "shiva", "jade_emperor" -> Items.BLAZE_ROD;
                case "apollo", "amaterasu", "ra", "shamash" -> Items.GLOWSTONE;
                case "hephaestus", "pele" -> Items.NETHERITE_PICKAXE;
                case "hermes", "loki", "sun_wukong", "maui" -> Items.GOLDEN_SWORD;
                case "hades", "hel", "mara", "tezcatlipoca" -> Items.NETHERITE_SWORD;
                case "anubis", "cernunnos" -> Items.BONE;
                case "freya", "isis", "mokosh", "hathor", "tane" -> Items.POPPY;
                case "inari", "dagda", "ganesha" -> Items.EMERALD;
                case "quetzalcoatl", "fuujin", "stribog" -> Items.FEATHER;
                case "vishnu" -> Items.TRIDENT;
                case "durga" -> Items.DIAMOND_SWORD;
                case "nezha" -> Items.BLAZE_ROD;
                case "izanagi", "izanami", "susanoo" -> Items.IRON_SWORD;
                case "tsukuyomi" -> Items.AMETHYST_SHARD;
                case "horus" -> Items.BOW;
                case "ishtar" -> Items.GOLDEN_SWORD;
                case "yarilo", "dazhbog" -> Items.SUNFLOWER;
                case "morrigan" -> Items.CROSSBOW;
                case "baldr" -> Items.GLOWSTONE;
                default -> Items.IRON_SWORD;
            };
            Item offhand = switch (id) {
                case "zeus", "thor", "perun", "raijin", "set" -> Items.LIGHTNING_ROD;
                case "poseidon", "sobek", "dragon_king", "tangaroa" -> Items.HEART_OF_THE_SEA;
                case "athena", "heimdall", "vishnu", "jade_emperor" -> Items.SHIELD;
                case "apollo", "amaterasu", "ra", "shamash", "baldr" -> Items.GLOWSTONE;
                case "odin", "thoth", "enki", "hecate", "shiva" -> Items.AMETHYST_SHARD;
                case "freya", "isis", "mokosh", "hathor", "tane" -> Items.GLOW_BERRIES;
                case "morrigan", "hel", "hades", "mara" -> Items.WITHER_ROSE;
                case "inari", "dagda", "ganesha" -> Items.EMERALD;
                case "quetzalcoatl", "fuujin", "stribog" -> Items.FEATHER;
                case "yarilo", "dazhbog" -> Items.SUNFLOWER;
                case "pele", "hephaestus", "svarog" -> Items.FIRE_CHARGE;
                case "loki", "sun_wukong", "maui" -> Items.GOLDEN_APPLE;
                default -> Items.TOTEM_OF_UNDYING;
            };
            return new DeityLook(primary, secondary, head, relic, offhand);
        }

        private static int tint(int color, int amount) {
            int r = Math.min(255, ((color >> 16) & 255) + amount);
            int g = Math.min(255, ((color >> 8) & 255) + amount / 2);
            int b = Math.min(255, (color & 255) + amount / 3);
            return (r << 16) | (g << 8) | b;
        }
    }

    private void renderGodModel(GuiGraphics graphics, int centerX, int bottomY, int scale,
                                int mouseX, int mouseY) {
        DeityLook look = DeityLook.forDeity(selectedDeity.id(), selectedPantheon);
        Item uniqueRelic = WorldsBeyondItems.deityRelic(selectedDeity.id());
        net.minecraft.world.item.ItemStack artifact = uniqueRelic != null
            ? uniqueRelic.getDefaultInstance() : new net.minecraft.world.item.ItemStack(look.relic());
        net.minecraft.world.item.ItemStack crown = new net.minecraft.world.item.ItemStack(look.headgear());
        net.minecraft.world.item.ItemStack symbol = new net.minecraft.world.item.ItemStack(look.offhand());
        long time = System.currentTimeMillis();
        float angle = (time % 6000L) * 0.06F;
        float orbit = (float) Math.sin(time / 650.0D) * 4.0F;
        float sideOrbit = (float) Math.cos(time / 900.0D) * 3.0F;
        float itemScale = scale >= 60 ? 2.5F : 1.7F;
        float relicBreath = 1.0F + (float) Math.sin(time / 520.0D) * 0.035F;

        // The patron's relic breathes gently while its two insignia follow separate orbits.
        renderFloatingItem(graphics, artifact, centerX, bottomY - 28, 0, 0,
            itemScale * relicBreath, angle);
        renderFloatingItem(graphics, crown, centerX, bottomY - 28,
            -34 - Math.round(sideOrbit), (int) (-17 + orbit),
            scale >= 60 ? 1.15F : 0.8F, -angle * 0.55F);
        renderFloatingItem(graphics, symbol, centerX, bottomY - 28,
            34 + Math.round(sideOrbit), (int) (-17 - orbit),
            scale >= 60 ? 1.15F : 0.8F, angle * 0.45F);
    }

    private void renderFloatingItem(GuiGraphics graphics, net.minecraft.world.item.ItemStack stack,
                                    int centerX, int centerY, int offsetX, int offsetY,
                                    float scale, float angle) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX + offsetX, centerY + offsetY, 0.0F);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(angle));
        pose.scale(scale, scale, 1.0F);
        graphics.renderItem(stack, -8, -8);
        pose.popPose();
    }

    /** Ornate frame whose material, glow and corner marks follow the active pantheon. */
    private ResourceLocation pantheonTexture(int index) {
        if (index < 0 || index >= PANTHEONS.length) {
            throw new IllegalArgumentException("Invalid pantheon texture index: " + index);
        }
        return ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID,
            "textures/gui/pantheon_" + PANTHEONS[index] + ".png");
    }

    private ResourceLocation pantheonPanelTexture() {
        return pantheonTexture(selectedPantheon.ordinal());
    }

    private ResourceLocation pantheonSigilTexture(DivineCatalog.Pantheon pantheon) {
        return ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID,
            "textures/gui/divine/pantheons/" + PANTHEONS[pantheon.ordinal()] + ".png");
    }

    private ResourceLocation deitySigilTexture(String deityId) {
        return ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID,
            "textures/gui/divine/deities/" + deityId + ".png");
    }

    private void drawPantheonFrame(GuiGraphics g, int x, int y, int w, int h) {
        int border = theme.border();
        int accent = theme.accent();
        int glow = theme.glow();
        g.fill(x, y, x + w, y + 2, border);
        g.fill(x, y + h - 2, x + w, y + h, border);
        g.fill(x, y, x + 2, y + h, border);
        g.fill(x + w - 2, y, x + w, y + h, border);
        int corner = 10;
        g.fill(x + 5, y + 5, x + 5 + corner, y + 7, accent);
        g.fill(x + 5, y + 5, x + 7, y + 5 + corner, accent);
        g.fill(x + w - 5 - corner, y + 5, x + w - 5, y + 7, accent);
        g.fill(x + w - 7, y + 5, x + w - 5, y + 5 + corner, accent);
        g.fill(x + 5, y + h - 7, x + 5 + corner, y + h - 5, accent);
        g.fill(x + 5, y + h - 5 - corner, x + 7, y + h - 5, accent);
        g.fill(x + w - 5 - corner, y + h - 7, x + w - 5, y + h - 5, accent);
        g.fill(x + w - 7, y + h - 5 - corner, x + w - 5, y + h - 5, accent);
        g.fill(x + 4, y + 4, x + w - 4, y + 5, glow);
        g.fill(x + 4, y + h - 5, x + w - 4, y + h - 4, glow);
        g.fill(x + w / 2 - 18, y + 1, x + w / 2 + 18, y + 3, glow);
        g.fill(x + w / 2 - 12, y + h - 3, x + w / 2 + 12, y + h - 1, glow);
    }

    private void drawPantheonArchitecture(GuiGraphics g, int x, int y) {
        int a = theme.border(), hi = theme.accent();
        g.drawCenteredString(font, theme.emblem() + "  " + theme.motif() + "  " + theme.emblem(),
            x + 151, y + 8, hi);
        g.fill(x + 35, y + 199, x + 267, y + 202, a);
        g.fill(x + 48, y + 203, x + 254, y + 206, hi);
        // Keep the deity and blessing text unobstructed: temple pillars used to cross both.
        g.fill(x + 25, y + 14, x + 31, y + 20, a);
        g.fill(x + 271, y + 14, x + 277, y + 20, a);
        for (int i = 0; i < 5; i++) {
            int dx = 88 + i * 31;
            g.fill(x + dx, y + 31, x + dx + 2, y + 36, a);
            g.fill(x + dx - 2, y + 33, x + dx + 4, y + 35, hi);
        }
    }

    /** Pantheon halo frames the selected deity's rotating artifact. */
    private void renderGodAura(GuiGraphics g, int centerX, int centerY) {
        DeityLook look = DeityLook.forDeity(selectedDeity.id(), selectedPantheon);
        int accent = theme.accent();
        int border = theme.border();
        int glow = theme.glow();
        int deityPrimary = 0xFF000000 | look.primaryColor();
        int deitySecondary = 0xFF000000 | look.secondaryColor();

        // Layered halo behind the head and shoulders.
        g.fill(centerX - 34, centerY - 42, centerX + 34, centerY - 40, border);
        g.fill(centerX - 42, centerY - 34, centerX - 40, centerY + 28, border);
        g.fill(centerX + 40, centerY - 34, centerX + 42, centerY + 28, border);
        g.fill(centerX - 30, centerY - 38, centerX + 30, centerY - 36, accent);
        g.fill(centerX - 36, centerY - 30, centerX - 34, centerY + 22, accent);
        g.fill(centerX + 34, centerY - 30, centerX + 36, centerY + 22, accent);

        // Crown-like rays and a rotating segmented sigil.
        for (int i = 0; i < 7; i++) {
            int dx = (i - 3) * 11;
            int rayHeight = 8 + (3 - Math.abs(i - 3)) * 4;
            g.fill(centerX + dx - 1, centerY - 44 - rayHeight,
                centerX + dx + 2, centerY - 42, glow);
        }
        long tick = System.currentTimeMillis() / 35L;
        double phase = tick * 0.012D;
        double breath = 1.0D + Math.sin(tick * 0.035D) * 0.035D;

        // Inner rotating ring: long marks identify the four sacred directions.
        for (int i = 0; i < 16; i++) {
            double angle = (Math.PI * 2.0D * i / 16.0D) + phase;
            int inner = 48;
            int outer = i % 4 == 0 ? 58 : 53;
            int x1 = centerX + (int) (Math.cos(angle) * inner);
            int y1 = centerY + (int) (Math.sin(angle) * inner);
            int x2 = centerX + (int) (Math.cos(angle) * outer);
            int y2 = centerY + (int) (Math.sin(angle) * outer);
            int sigilColor = i % 4 == 0 ? deitySecondary
                : i % 2 == 0 ? deityPrimary : border;
            g.fill(Math.min(x1, x2), Math.min(y1, y2),
                Math.max(x1, x2) + 2, Math.max(y1, y2) + 2, sigilColor);
        }

        // Outer orbit has a slower independent rotation and a soft breathing radius.
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0D * i / 24.0D) - phase * 0.42D;
            int inner = (int) (60.0D * breath);
            int outer = inner + (i % 6 == 0 ? 7 : 3);
            int x1 = centerX + (int) (Math.cos(angle) * inner);
            int y1 = centerY + (int) (Math.sin(angle) * inner);
            int x2 = centerX + (int) (Math.cos(angle) * outer);
            int y2 = centerY + (int) (Math.sin(angle) * outer);
            int runeColor = i % 6 == 0 ? deitySecondary
                : i % 2 == 0 ? deityPrimary : glow;
            g.fill(Math.min(x1, x2), Math.min(y1, y2),
                Math.max(x1, x2) + 2, Math.max(y1, y2) + 2, runeColor);
            if (i % 6 == 0) {
                int sx = centerX + (int) (Math.cos(angle) * (outer + 3));
                int sy = centerY + (int) (Math.sin(angle) * (outer + 3));
                g.fill(sx - 1, sy - 1, sx + 2, sy + 2, deitySecondary);
            }
        }
        g.fill(centerX - 48, centerY + 30, centerX + 48, centerY + 32, border);
        g.fill(centerX - 38, centerY + 33, centerX + 38, centerY + 35, accent);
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

    private int drawWrappedLimited(GuiGraphics g, String value, int x, int y,
                                   int maxWidth, int maxLines, int color) {
        StringBuilder line = new StringBuilder();
        int lines = 0;
        String[] words = value.split(" ");
        for (int i = 0; i < words.length; i++) {
            String candidate = line.length() == 0 ? words[i] : line + " " + words[i];
            if (font.width(candidate) > maxWidth && line.length() > 0) {
                g.drawString(font, line.toString(), x, y + lines * 10, color);
                lines++;
                line = new StringBuilder(words[i]);
                if (lines >= maxLines) return lines;
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0 && lines < maxLines) {
            g.drawString(font, line.toString(), x, y + lines * 10, color);
            lines++;
        }
        return lines;
    }


    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean searchFocused = searchBox != null && searchBox.isFocused();
        if (keyCode == GLFW.GLFW_KEY_PAGE_UP
            || (!searchFocused && getFocused() == null && keyCode == GLFW.GLFW_KEY_LEFT)) {
            deityPage = Math.max(0, deityPage - 1);
            updateDeityButtons(visibleDeityPageSize);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN
            || (!searchFocused && getFocused() == null && keyCode == GLFW.GLFW_KEY_RIGHT)) {            List<DivineCatalog.Deity> entries = filteredDeities();
            int pages = Math.max(1, (entries.size() + visibleDeityPageSize - 1) / visibleDeityPageSize);
            deityPage = Math.min(pages - 1, deityPage + 1);
            updateDeityButtons(visibleDeityPageSize);
            return true;
        }
        if (!searchFocused && keyCode == GLFW.GLFW_KEY_F) {
            toggleFavorite(selectedDeity);
            return true;
        }
        if (!searchFocused && keyCode == GLFW.GLFW_KEY_V) {
            showFavoritesOnly = !showFavoritesOnly;
            deityPage = 0;
            invalidateDeityCache();
            updateDeityButtons(visibleDeityPageSize);
            if (favoritesFilterButton != null) {
                favoritesFilterButton.setMessage(Component.literal(favoritesFilterLabel()));
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (searchFocused) {
                List<DivineCatalog.Deity> entries = filteredDeities();
                if (!entries.isEmpty()) selectDeity(entries.get(0));
                return true;
            }
            if (getFocused() != null) return super.keyPressed(keyCode, scanCode, modifiers);
            confirmSelection();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }

    private record PantheonTheme(int backgroundTop, int backgroundBottom, int panel, int accent,
                                 int border, int glow, int title, int text, String subtitle,
                                 String emblem, String motif, String pathDescription) {
        private static final Map<DivineCatalog.Pantheon, PantheonTheme> CACHE = createCache();

        private static Map<DivineCatalog.Pantheon, PantheonTheme> createCache() {
            Map<DivineCatalog.Pantheon, PantheonTheme> themes =
                new EnumMap<>(DivineCatalog.Pantheon.class);
            for (DivineCatalog.Pantheon pantheon : DivineCatalog.Pantheon.values()) {
                themes.put(pantheon, create(pantheon));
            }
            return Map.copyOf(themes);
        }

        static PantheonTheme of(DivineCatalog.Pantheon p) {
            return CACHE.get(p);
        }

        private static PantheonTheme create(DivineCatalog.Pantheon p) {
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