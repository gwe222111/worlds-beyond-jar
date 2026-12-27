package com.worldsbeyond.client;

import com.worldsbeyond.core.DivineAbilityCatalog;
import com.worldsbeyond.core.DivineCatalog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;

import java.util.Locale;
import java.util.stream.Collectors;

/** Detailed, mobile-friendly preview of a patron's real active ability. */
public final class DivineAbilityInfoScreen extends Screen {
    private final Screen parent;
    private final DivineCatalog.Deity deity;

    public DivineAbilityInfoScreen(Screen parent, DivineCatalog.Deity deity) {
        super(Component.literal("Способность божественного покровителя"));
        this.parent = parent;
        this.deity = deity;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Назад к выбору бога"), button -> onClose())
            .bounds(width / 2 - 78, height - 29, 156, 20).build());
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int panelW = Math.min(560, width - 18);
        int panelH = Math.min(340, height - 42);
        int left = (width - panelW) / 2;
        int top = Math.max(6, (height - panelH - 28) / 2);
        int accent = accentFor(deity.pantheon());

        g.fillGradient(0, 0, width, height, 0xFF10131F, 0xFF070A12);
        g.fill(left, top, left + panelW, top + panelH, 0xEE1D2230);
        g.fill(left, top, left + panelW, top + 3, accent);
        g.fill(left, top + panelH - 2, left + panelW, top + panelH, accent);

        g.drawCenteredString(font, deity.name(), width / 2, top + 9, 0xFFFFE7AF);
        g.drawCenteredString(font, pantheonName(deity.pantheon()) + " • " + focusName(deity.focus()),
            width / 2, top + 23, 0xFFBFCBE0);

        DivineAbilityCatalog.Ability ability = DivineAbilityCatalog.byDeityId(deity.id());
        if (ability == null) {
            g.drawCenteredString(font, "Способность не найдена в каталоге.", width / 2, top + 55, 0xFFFF7777);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }

        int x = left + 14;
        int maxWidth = panelW - 28;
        int y = top + 42;

        g.drawString(font, "УНИКАЛЬНАЯ АКТИВНАЯ СПОСОБНОСТЬ", x, y, accent);
        y += 14;
        y += drawWrapped(g, ability.name(), x, y, maxWidth, 2, 0xFFFFE7AF) * 11 + 3;
        y += drawWrapped(g, ability.description(), x, y, maxWidth, height < 390 ? 2 : 3, 0xFFE7EAF2) * 10 + 5;

        g.drawString(font, "УСИЛЕНИЯ НА ИГРОКЕ", x, y, accent);
        y += 13;
        String selfEffects = ability.selfEffects().stream()
            .map(spec -> effectName(spec.effect()) + " " + amplifierLevel(spec.amplifier())
                + " (" + (spec.durationTicks() / 20) + " сек.)")
            .collect(Collectors.joining(", "));
        y += drawWrapped(g, selfEffects, x, y, maxWidth, height < 390 ? 2 : 3, 0xFFDCE8F7) * 10 + 5;

        g.drawString(font, "ВОЗДЕЙСТВИЕ НА ПРОТИВНИКОВ", x, y, accent);
        y += 13;
        if (ability.hostileEffect() == null) {
            y += drawWrapped(g,
                "Прямого ослабления врагов нет — способность усиливает самого игрока.",
                x, y, maxWidth, 2, 0xFFDCE8F7) * 10 + 3;
        } else {
            String hostile = effectName(ability.hostileEffect()) + " "
                + amplifierLevel(ability.hostileAmplifier()) + " • "
                + (ability.hostileDurationTicks() / 20) + " сек. • радиус "
                + String.format(Locale.ROOT, "%.1f", ability.radius()) + " блока";
            y += drawWrapped(g, hostile, x, y, maxWidth, 2, 0xFFDCE8F7) * 10 + 3;
        }

        String cooldown = "Базовая перезарядка: " + (ability.cooldownTicks() / 20) + " сек.";
        g.drawString(font, cooldown, x, y, 0xFFFFD27A);
        y += 13;
        y += drawWrapped(g,
            "Артефакт усиливает мощность, длительность и радиус; ранг также сокращает перезарядку.",
            x, y, maxWidth, 2, 0xFFBFCBE0) * 10 + 4;

        g.drawString(font, "ОБЫЧНОЕ БЛАГОСЛОВЕНИЕ", x, y, accent);
        y += 13;
        y += drawWrapped(g, deity.blessingSummary(), x, y, maxWidth, 2, 0xFFE7EAF2) * 10 + 4;

        g.drawString(font, "КАК ПРОБУДИТЬ", x, y, accent);
        y += 13;
        drawWrapped(g,
            "Нужен артефакт покровителя (первый ранг с 5-го уровня пути) и узел дерева «Пробуждение покровителя» (уровень пути 10). Активировать можно, держа артефакт в руке.",
            x, y, maxWidth, height < 390 ? 2 : 3, 0xFFDCE8F7);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private int drawWrapped(GuiGraphics g, String text, int x, int y,
                            int maxWidth, int maxLines, int color) {
        StringBuilder line = new StringBuilder();
        int lines = 0;
        String[] words = text.split(" ");
        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (font.width(candidate) > maxWidth && line.length() > 0) {
                g.drawString(font, line.toString(), x, y + lines * 10, color);
                lines++;
                line = new StringBuilder(word);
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

    private static String amplifierLevel(int amplifier) {
        return switch (amplifier) {
            case 0 -> "I";
            case 1 -> "II";
            case 2 -> "III";
            default -> "IV";
        };
    }

    private static String effectName(MobEffect effect) {
        var key = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        if (key == null) return "Неизвестный эффект";
        return switch (key.getPath()) {
            case "damage_boost" -> "Сила";
            case "movement_speed" -> "Скорость";
            case "slow_falling" -> "Медленное падение";
            case "damage_resistance" -> "Сопротивление урону";
            case "absorption" -> "Поглощение";
            case "water_breathing" -> "Подводное дыхание";
            case "dolphins_grace" -> "Подводная скорость";
            case "regeneration" -> "Регенерация";
            case "night_vision" -> "Ночное зрение";
            case "fire_resistance" -> "Огнестойкость";
            case "dig_speed" -> "Скорость копания";
            case "luck" -> "Удача";
            case "invisibility" -> "Невидимость";
            case "jump" -> "Прыгучесть";
            case "movement_slowdown" -> "Замедление";
            case "weakness" -> "Слабость";
            case "glowing" -> "Свечение";
            case "blindness" -> "Слепота";
            default -> key.getPath().replace('_', ' ');
        };
    }

    private static int accentFor(DivineCatalog.Pantheon pantheon) {
        return switch (pantheon) {
            case GREEK, EGYPTIAN, CHINESE -> 0xFFFFD36A;
            case NORSE -> 0xFF9BCDE8;
            case JAPANESE -> 0xFFFF777D;
            case SLAVIC, CELTIC -> 0xFF9EE3A8;
            case HINDU -> 0xFFFFB45C;
            case AZTEC -> 0xFFFFB65C;
            case MESOPOTAMIAN -> 0xFF80C8E8;
            case POLYNESIAN -> 0xFFFF9872;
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

    private static String focusName(DivineCatalog.Focus focus) {
        return switch (focus) {
            case COMBAT -> "Бой"; case MAGIC -> "Магия"; case DEFENSE -> "Защита";
            case RECOVERY -> "Восстановление"; case EXPLORATION -> "Исследование";
            case ELEMENTAL -> "Стихии"; case BALANCED -> "Равновесие";
        };
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
