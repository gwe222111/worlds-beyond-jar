package com.worldsbeyond.client;

import com.worldsbeyond.core.DivineAbilityCatalog;
import com.worldsbeyond.core.DivineCatalog;
import com.worldsbeyond.core.DivineArtifactPowerCatalog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;
import java.util.stream.Collectors;

/** Detailed, mobile-friendly preview of a patron's real active ability. */
public final class DivineAbilityInfoScreen extends Screen {
    private final Screen parent;
    private final DivineCatalog.Deity deity;
    private final DivineAbilityCatalog.Ability ability;
    private final ItemStack relicStack;
    private final DivineArtifactPowerCatalog.Power relicPower;
    private final int[] ambientX = new int[28];
    private final int[] ambientY = new int[28];
    private final boolean[] ambientBright = new boolean[28];
    private int ambientWidth = -1;
    private int ambientHeight = -1;
    private long ambientTick = Long.MIN_VALUE;

    public DivineAbilityInfoScreen(Screen parent, DivineCatalog.Deity deity) {
        super(Component.literal("Способность божественного покровителя"));
        this.parent = parent;
        this.deity = deity;
        this.ability = DivineAbilityCatalog.byDeityId(deity.id());
        net.minecraft.world.item.Item relic = com.worldsbeyond.core.WorldsBeyondItems.deityRelic(deity.id());
        this.relicStack = relic == null ? ItemStack.EMPTY : relic.getDefaultInstance();
        this.relicPower = DivineArtifactPowerCatalog.byDeityId(deity.id());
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
        int panelW = Math.max(1, Math.min(560, width - 18));
        int panelH = Math.max(1, Math.min(340, height - 42));
        int left = (width - panelW) / 2;
        int top = Math.max(6, (height - panelH - 28) / 2);
        int accent = accentFor(deity.pantheon());
        int secondary = secondaryFor(deity.pantheon());
        int pale = 0xFFE7EAF2;
        long now = System.currentTimeMillis();
        long tick = now / 220L;
        updateAmbientParticles(tick);

        g.fillGradient(0, 0, width, height, 0xFF080D18, 0xFF111827);
        for (int i = 0; i < ambientX.length; i++) {
            int sx = ambientX[i];
            int sy = ambientY[i];
            g.fill(sx, sy, sx + (i % 6 == 0 ? 2 : 1), sy + 1,
                ambientBright[i] ? accent : 0x557F9BB8);
        }

        // Layered reliquary frame, tinted by the deity's pantheon.
        g.fill(left + 4, top + 5, left + panelW + 4, top + panelH + 5, 0x77000000);
        g.fill(left, top, left + panelW, top + panelH, 0xF018202E);
        g.fill(left, top, left + panelW, top + 3, accent);
        g.fill(left, top + panelH - 2, left + panelW, top + panelH, accent);
        g.fill(left, top, left + 2, top + panelH, 0xFF46546A);
        g.fill(left + panelW - 2, top, left + panelW, top + panelH, 0xFF46546A);
        g.fill(left + 7, top + 7, left + panelW - 7, top + 8, 0x557F9BB8);
        g.fill(left + 7, top + panelH - 8, left + panelW - 7, top + panelH - 7, 0x557F9BB8);

        g.drawCenteredString(font, themeEmblem(deity.pantheon()) + "  " + deity.name()
            + "  " + themeEmblem(deity.pantheon()), width / 2, top + 10, 0xFFFFE7AF);
        g.drawCenteredString(font, pantheonName(deity.pantheon()) + " • " + focusName(deity.focus()),
            width / 2, top + 23, 0xFFBFCBE0);

        if (ability == null) {
            g.drawCenteredString(font, "Способность не найдена в каталоге.",
                width / 2, top + 55, 0xFFFF7777);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }

        if (panelH < 270 || panelW < 430) {
            renderCompactAbility(g, left, top, panelW, panelH, accent, secondary, pale, ability);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }

        int innerX = left + 12;
        int innerW = panelW - 24;
        int headerTop = top + 36;
        drawCard(g, innerX, headerTop, innerW, 68, accent, secondary);
        if (!relicStack.isEmpty()) {
            drawRelicSeal(g, innerX + 10, headerTop + 12, accent, secondary);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(innerX + 32, headerTop + 34, 0.0F);
            float relicPulse = 1.0F + (float) Math.sin(now / 520.0D) * 0.035F;
            pose.scale(relicPulse, relicPulse, 1.0F);
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(
                (float) Math.sin(now / 1300.0D) * 2.0F));
            g.renderItem(relic.getDefaultInstance(), -8, -8);
            pose.popPose();
        }
        g.drawString(font, "УНИКАЛЬНАЯ СПОСОБНОСТЬ", innerX + 62, headerTop + 9, accent);
        g.fill(innerX + 62, headerTop + 20, innerX + innerW - 12, headerTop + 21, secondary);
        drawWrapped(g, ability.name(), innerX + 62, headerTop + 25,
            innerW - 74, 1, 0xFFFFE7AF);
        drawWrapped(g, ability.description(), innerX + 62, headerTop + 40,
            innerW - 74, 2, pale);

        int gap = 8;
        int colW = (innerW - gap) / 2;
        int leftX = innerX;
        int rightX = innerX + colW + gap;
        int bodyTop = top + 112;
        int cardBottom = Math.min(top + 230, top + panelH - 104);
        int cardH = cardBottom - bodyTop;
        drawCard(g, leftX, bodyTop, colW, cardH, accent, secondary);
        drawCard(g, rightX, bodyTop, colW, cardH, accent, secondary);

        g.drawString(font, "✧  УСИЛЕНИЯ НА ТЕБЕ", leftX + 9, bodyTop + 9, accent);
        int effectY = bodyTop + 25;
        for (int i = 0; i < ability.selfEffects().size(); i++) {
            DivineAbilityCatalog.EffectSpec spec = ability.selfEffects().get(i);
            int rowY = effectY + i * 23;
            if (rowY + 19 > bodyTop + cardH - 4) break;
            g.fill(leftX + 7, rowY, leftX + colW - 7, rowY + 19, 0x66394455);
            g.fill(leftX + 7, rowY, leftX + 9, rowY + 19, accent);
            String effect = effectGlyph(spec.effect()) + "  "
                + effectName(spec.effect()) + " " + amplifierLevel(spec.amplifier());
            g.drawString(font, font.plainSubstrByWidth(effect, colW - 30),
                leftX + 14, rowY + 2, 0xFFFFE7AF);
            g.drawString(font, (spec.durationTicks() / 20) + " сек.",
                leftX + 14, rowY + 10, 0xFFBFCBE0);
            int durationW = Math.max(8, Math.min(colW - 30,
                (int) ((colW - 30) * Math.min(1.0D, spec.durationTicks() / 2400.0D))));
            g.fill(leftX + 14, rowY + 17, leftX + 14 + durationW, rowY + 18, secondary);
        }

        g.drawString(font, "☄  НА ПРОТИВНИКАХ", rightX + 9, bodyTop + 9, accent);
        if (ability.hostileEffect() == null) {
            drawWrapped(g, "Способность усиливает только самого игрока.",
                rightX + 9, bodyTop + 27, colW - 18, 3, pale);
        } else {
            drawWrapped(g, effectGlyph(ability.hostileEffect()) + "  "
                + effectName(ability.hostileEffect()) + " "
                + amplifierLevel(ability.hostileAmplifier()),
                rightX + 9, bodyTop + 27, colW - 18, 2, 0xFFFFE7AF);
            drawWrapped(g, (ability.hostileDurationTicks() / 20) + " сек. • радиус "
                + String.format(Locale.ROOT, "%.1f", ability.radius()) + " блока",
                rightX + 9, bodyTop + 48, colW - 18, 2, pale);
        }
        int cooldownY = bodyTop + cardH - 27;
        g.fill(rightX + 7, cooldownY, rightX + colW - 7, cooldownY + 19, 0x663B3020);
        g.drawString(font, "⌛  ПЕРЕЗАРЯДКА", rightX + 13, cooldownY + 2, 0xFFFFD27A);
        g.drawString(font, (ability.cooldownTicks() / 20) + " секунд",
            rightX + 13, cooldownY + 10, 0xFFFFE7AF);
        int meterX = rightX + Math.max(72, colW - 62);
        int meterW = Math.max(28, rightX + colW - 14 - meterX);
        int litSegments = Math.max(1, Math.min(6,
            (int) Math.ceil(ability.cooldownTicks() / 400.0D)));
        for (int i = 0; i < 6; i++) {
            int sx = meterX + i * (meterW / 6);
            int sw = Math.max(2, (meterW / 6) - 2);
            g.fill(sx, cooldownY + 7, sx + sw, cooldownY + 10,
                i < litSegments ? secondary : 0x554C596B);
        }

        int footerTop = bodyTop + cardH + 7;
        int footerH = top + panelH - 12 - footerTop;
        drawCard(g, innerX, footerTop, innerW, footerH, accent, secondary);
        int halfY = footerTop + 9;
        g.drawString(font, "✦  ПАССИВНАЯ СИЛА АРТЕФАКТА", innerX + 9, halfY, accent);
        if (relicPower != null) {
            drawWrapped(g, relicPower.name() + " — " + relicPower.description(), innerX + 9,
                halfY + 12, innerW - 18, 2, pale);
        }
        int awakenY = halfY + 37;
        if (footerH > 42) {
            g.fill(innerX + 8, awakenY - 3, innerX + innerW - 8, awakenY - 2, 0x557F9BB8);
            g.drawString(font, "УСЛОВИЕ ПРОБУЖДЕНИЯ", innerX + 9, awakenY, accent);
            drawWrapped(g, DivineArtifactPowerCatalog.triggerDescription(deity.id()),
                innerX + 9, awakenY + 12, innerW - 18, 2, 0xFFBFCBE0);
        }
        if (footerH > 72) {
            int railY = footerTop + footerH - 8;
            g.drawString(font, "РЕЛИКВИЯ: 5 / 57 / 108 / 159 / 211 / 262 / 313 / 364",
                innerX + 9, railY - 20, secondary);
            g.drawString(font, "ПАССИВНЫЙ РЕЗОНАНС: I • 108  /  II • 262  /  ИСТИННАЯ ФОРМА • 364",
                innerX + 9, railY - 10, accent);
            int railX = innerX + 56;
            int railWidth = innerW - 68;
            int gapWidth = 3;
            int segmentWidth = Math.max(5, (railWidth - gapWidth * 7) / 8);
            for (int i = 0; i < 8; i++) {
                int sx = railX + i * (segmentWidth + gapWidth);
                g.fill(sx, railY - 2, sx + segmentWidth, railY + 2,
                    i == 7 ? secondary : (i % 2 == 0 ? accent : 0x887F9BB8));
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void updateAmbientParticles(long tick) {
        if (ambientWidth != width || ambientHeight != height) {
            ambientWidth = width;
            ambientHeight = height;
            for (int i = 0; i < ambientX.length; i++) {
                ambientX[i] = Math.floorMod(i * 83 + 17, Math.max(1, width));
                ambientY[i] = Math.floorMod(i * 47 + 23, Math.max(1, height));
            }
            ambientTick = Long.MIN_VALUE;
        }
        if (ambientTick == tick) return;
        for (int i = 0; i < ambientBright.length; i++) {
            ambientBright[i] = (int) (Math.sin((tick + i * 5L) * 0.18D) * 2.0D) > 0;
        }
        ambientTick = tick;
    }

    private void renderCompactAbility(GuiGraphics g, int left, int top, int panelW,
                                       int panelH, int accent, int secondary, int pale,
                                       DivineAbilityCatalog.Ability ability) {
        int innerX = left + 12;
        int innerW = Math.max(1, panelW - 24);
        int headerTop = top + 36;
        int headerH = Math.min(58, Math.max(42, panelH - 98));
        drawCard(g, innerX, headerTop, innerW, headerH, accent, secondary);

        int textX = innerX + 10;
        int textW = innerW - 20;
        if (!relicStack.isEmpty() && innerW >= 118) {
            drawRelicSeal(g, innerX + 7, headerTop + 5, accent, secondary);
            g.renderItem(relic.getDefaultInstance(), innerX + 21, headerTop + 21);
            textX = innerX + 56;
            textW = innerW - 66;
        }
        g.drawString(font, font.plainSubstrByWidth("АКТИВНАЯ СПОСОБНОСТЬ", textW),
            textX, headerTop + 7, accent);
        g.drawString(font, font.plainSubstrByWidth(ability.name(), textW),
            textX, headerTop + 20, 0xFFFFE7AF);
        if (headerH >= 54) {
            drawWrapped(g, ability.description(), textX, headerTop + 33,
                textW, 2, pale);
        }

        int bodyY = headerTop + headerH + 8;
        int bottomY = Math.max(bodyY, top + panelH - 34);
        int bodyH = bottomY - bodyY;
        if (bodyH <= 0) return;
        drawCard(g, innerX, bodyY, innerW, bodyH, accent, secondary);
        if (bodyH >= 18) {
            g.drawString(font, "✧  ТВОИ УСИЛЕНИЯ",
                innerX + 8, bodyY + 6, accent);
        }

        StringBuilder effects = new StringBuilder();
        for (DivineAbilityCatalog.EffectSpec spec : ability.selfEffects()) {
            if (effects.length() > 0) effects.append(" • ");
            effects.append(effectGlyph(spec.effect())).append(" ")
                .append(effectName(spec.effect())).append(" ")
                .append(amplifierLevel(spec.amplifier())).append(" (")
                .append(spec.durationTicks() / 20).append("с)");
        }
        if (bodyH >= 34) {
            drawWrapped(g, effects.toString(), innerX + 8, bodyY + 18,
                Math.max(1, innerW - 16), bodyH >= 64 ? 2 : 1, 0xFFFFE7AF);
        }
        if (bodyH >= 62) {
            if (relicPower != null) {
                String relicLine = "РЕЛИКВИЯ: " + relicPower.name();
                g.drawString(font, font.plainSubstrByWidth(relicLine, innerW - 16),
                    innerX + 8, bodyY + bodyH - 24, accent);
            }
        }
        if (bodyH >= 48) {
            String target = ability.hostileEffect() == null ? "ТОЛЬКО НА ТЕБЕ"
                : effectName(ability.hostileEffect()) + " • РАДИУС "
                    + String.format(Locale.ROOT, "%.1f", ability.radius()) + " БЛ.";
            String stats = target + " • " + (ability.cooldownTicks() / 20) + "С ПЕРЕЗАРЯДКА";
            g.drawString(font, font.plainSubstrByWidth(stats, innerW - 16),
                innerX + 8, bodyY + bodyH - 12, secondary);
        }
    }

    private void drawCard(GuiGraphics g, int x, int y, int w, int h,
                          int accent, int secondary) {
        g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x44000000);
        g.fill(x, y, x + w, y + h, 0xAA202A3A);
        g.fill(x + 5, y, x + w - 5, y + 1, secondary);
        g.fill(x + 5, y + h - 1, x + w - 5, y + h, 0x557F9BB8);
        g.fill(x, y, x + 2, y + h, accent);
        g.fill(x + w - 1, y, x + w, y + h, 0x557F9BB8);
        int corner = Math.min(8, Math.max(3, h / 5));
        g.fill(x + 2, y + 2, x + 2 + corner, y + 3, secondary);
        g.fill(x + 2, y + 2, x + 3, y + 2 + corner, secondary);
        g.fill(x + w - 2 - corner, y + 2, x + w - 2, y + 3, secondary);
        g.fill(x + w - 3, y + 2, x + w - 2, y + 2 + corner, secondary);
    }

    private void drawRelicSeal(GuiGraphics g, int x, int y, int accent, int secondary) {
        g.fill(x, y, x + 44, y + 44, 0xAA111927);
        g.fill(x + 2, y + 2, x + 42, y + 3, secondary);
        g.fill(x + 2, y + 41, x + 42, y + 42, secondary);
        g.fill(x + 2, y + 2, x + 3, y + 42, accent);
        g.fill(x + 41, y + 2, x + 42, y + 42, accent);
        g.fill(x + 7, y + 7, x + 37, y + 8, 0x557F9BB8);
        g.fill(x + 7, y + 36, x + 37, y + 37, 0x557F9BB8);
        long time = System.currentTimeMillis();
        double phase = time / 1150.0D;
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2.0D * i / 8.0D + phase;
            int sx = x + 22 + (int) (Math.cos(angle) * 19.0D);
            int sy = y + 22 + (int) (Math.sin(angle) * 19.0D);
            g.fill(sx - 1, sy - 1, sx + 2, sy + 2, i % 2 == 0 ? secondary : accent);
        }
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI * 2.0D * i / 4.0D - phase * 0.55D;
            int sx = x + 22 + (int) (Math.cos(angle) * 14.0D);
            int sy = y + 22 + (int) (Math.sin(angle) * 14.0D);
            g.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFFEEE5C8);
        }
    }

    private static String themeEmblem(DivineCatalog.Pantheon pantheon) {
        return switch (pantheon) {
            case GREEK -> "♜"; case NORSE -> "ᚱ"; case EGYPTIAN -> "☼";
            case JAPANESE -> "鳥"; case SLAVIC -> "☀"; case CELTIC -> "✥";
            case CHINESE -> "龍"; case HINDU -> "ॐ"; case AZTEC -> "◉";
            case MESOPOTAMIAN -> "𒀭"; case POLYNESIAN -> "◈";
        };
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

    private static String effectGlyph(MobEffect effect) {
        var key = ForgeRegistries.MOB_EFFECTS.getKey(effect);
        if (key == null) return "✦";
        return switch (key.getPath()) {
            case "damage_boost", "strength" -> "⚔";
            case "damage_resistance", "resistance" -> "⬡";
            case "regeneration", "absorption" -> "♥";
            case "movement_speed", "jump" -> "➤";
            case "fire_resistance", "slow_falling" -> "☼";
            case "water_breathing", "dolphins_grace" -> "≈";
            case "night_vision", "invisibility" -> "◉";
            case "dig_speed", "luck" -> "✧";
            case "weakness", "movement_slowdown", "blindness" -> "◌";
            case "glowing" -> "✦";
            default -> "◇";
        };
    }

    private static String effectName(MobEffect effect) {
        var key = ForgeRegistries.MOB_EFFECTS.getKey(effect);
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

    private static int secondaryFor(DivineCatalog.Pantheon pantheon) {
        return switch (pantheon) {
            case GREEK -> 0xFF8ED1FF;
            case NORSE -> 0xFFE3F2FF;
            case EGYPTIAN -> 0xFFFFEEA0;
            case JAPANESE -> 0xFFFFC4CD;
            case SLAVIC -> 0xFFD9F2B8;
            case CELTIC -> 0xFFBDECC7;
            case CHINESE -> 0xFFFFE4A1;
            case HINDU -> 0xFFFFD1A8;
            case AZTEC -> 0xFFFFD29A;
            case MESOPOTAMIAN -> 0xFFB8E9FC;
            case POLYNESIAN -> 0xFFFFCCB3;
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
