package com.worldsbeyond.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One bound artifact for each canonical deity. */
public final class DivineArtifactCatalog {
    public record Artifact(String deityId, String itemId, String name, String origin) {
        /** Resolved lazily so catalogue and progression tests do not bootstrap Minecraft effects. */
        public String abilityName() {
            DivineAbilityCatalog.Ability ability = DivineAbilityCatalog.byDeityId(deityId);
            return ability == null ? "Пробуждение покровителя" : ability.name();
        }

        public String abilityDescription() {
            DivineAbilityCatalog.Ability ability = DivineAbilityCatalog.byDeityId(deityId);
            return ability == null ? "Сила божества ещё не раскрыта." : ability.description();
        }
    }

    private static final Map<String, Artifact> ARTIFACTS = create();

    private DivineArtifactCatalog() {}

    private static Map<String, Artifact> create() {
        Map<String, Artifact> result = new LinkedHashMap<>();
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            String epithet = switch (deity.focus()) {
                case COMBAT -> "Печать доблести";
                case MAGIC -> "Око тайного знания";
                case DEFENSE -> "Эгида вечности";
                case RECOVERY -> "Слеза жизни";
                case EXPLORATION -> "Знак странника";
                case ELEMENTAL -> "Сердце стихии";
                case BALANCED -> "Знак равновесия";
            };
            String pantheon = switch (deity.pantheon()) {
                case GREEK -> "Олимпийский пантеон";
                case NORSE -> "Северный пантеон";
                case EGYPTIAN -> "Пантеон Нила";
                case JAPANESE -> "Небесный пантеон Японии";
                case SLAVIC -> "Славянский пантеон";
                case CELTIC -> "Кельтский пантеон";
                case CHINESE -> "Небесный двор Поднебесной";
                case HINDU -> "Пантеон Дэвов";
                case AZTEC -> "Пантеон Пятого Солнца";
                case MESOPOTAMIAN -> "Междуречный пантеон";
                case POLYNESIAN -> "Пантеон островов";
            };
            String name = epithet + " " + deity.name();
            String origin = "Связана с пантеоном: " + pantheon + ". "
                + deity.blessingSummary() + ".";
            Artifact artifact = new Artifact(deity.id(), deity.id() + "_relic", name, origin);
            if (result.putIfAbsent(deity.id(), artifact) != null) {
                throw new IllegalStateException("Duplicate deity artifact: " + deity.id());
            }
        }
        return Map.copyOf(result);
    }

    public static Artifact byDeityId(String deityId) {
        return ARTIFACTS.get(deityId);
    }

    public static Artifact byRelicItemId(String itemId) {
        if (itemId == null || !itemId.endsWith("_relic")) return null;
        return byDeityId(itemId.substring(0, itemId.length() - "_relic".length()));
    }

    public static List<Artifact> all() {
        return List.copyOf(ARTIFACTS.values());
    }
}
