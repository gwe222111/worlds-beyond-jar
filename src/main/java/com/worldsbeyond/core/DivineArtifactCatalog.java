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
            String name = artifactName(deity.id(), deity.name(), epithet);
            String origin = "Связана с пантеоном: " + pantheon + ". "
                + deity.blessingSummary() + ".";
            Artifact artifact = new Artifact(deity.id(), deity.id() + "_relic", name, origin);
            if (result.putIfAbsent(deity.id(), artifact) != null) {
                throw new IllegalStateException("Duplicate deity artifact: " + deity.id());
            }
        }
        return Map.copyOf(result);
    }

    private static String artifactName(String id, String deityName, String fallback) {
        String title = switch (id) {
            case "zeus" -> "Сердце Громовержца"; case "athena" -> "Эгида Паллады";
            case "ares" -> "Печать Кровавой Клятвы"; case "poseidon" -> "Трезубец Прилива";
            case "apollo" -> "Солнечный Диск"; case "hephaestus" -> "Искра Первокузни";
            case "hermes" -> "Крылатая Сандалия"; case "hades" -> "Ключ Аида";
            case "hecate" -> "Тройная Лунная Печать"; case "odin" -> "Око Всеотца";
            case "thor" -> "Осколок Мьёльнира"; case "freya" -> "Слеза Ванов";
            case "tyr" -> "Клятва Правой Руки"; case "heimdall" -> "Око Биврёста";
            case "loki" -> "Маска Перевёртыша"; case "baldr" -> "Свет Бальдра";
            case "hel" -> "Ледяная Печать Хель"; case "ra" -> "Корона Полудня";
            case "anubis" -> "Весы Маат"; case "isis" -> "Узел Жизни";
            case "set" -> "Сердце Красной Бури"; case "horus" -> "Перо Небесного Сокола";
            case "thoth" -> "Папирус Мудрости"; case "hathor" -> "Систр Жизни";
            case "sobek" -> "Клык Речного Царя"; case "amaterasu" -> "Зеркало Рассвета";
            case "susanoo" -> "Печать Небесного Шторма"; case "tsukuyomi" -> "Лунный Осколок";
            case "izanagi" -> "Первозданный Камень"; case "izanami" -> "Зеркало Йоми";
            case "inari" -> "Лисья Монета"; case "raijin" -> "Барабанный Талисман";
            case "fuujin" -> "Веер Четырёх Ветров"; case "perun" -> "Громовой Камень";
            case "veles" -> "Посох Нави"; case "mokosh" -> "Прядь Судьбы";
            case "svarog" -> "Наковальня Небес"; case "dazhbog" -> "Солнечный Колос";
            case "stribog" -> "Перст Ветра"; case "mara" -> "Зеркало Морока";
            case "yarilo" -> "Венец Весеннего Солнца"; case "dagda" -> "Котёл Изобилия";
            case "morrigan" -> "Воронье Перо Войны"; case "lugh" -> "Знак Совершенного Мастерства";
            case "cernunnos" -> "Рог Дикого Леса"; case "jade_emperor" -> "Нефритовый Мандат";
            case "nezha" -> "Огненные Колёса"; case "dragon_king" -> "Жемчужина Морского Дракона";
            case "sun_wukong" -> "Золотой Обруч"; case "shiva" -> "Третий Глаз";
            case "vishnu" -> "Диск Сударшана"; case "durga" -> "Львиный Медальон";
            case "ganesha" -> "Бивень Преодоления"; case "quetzalcoatl" -> "Пернатый Плащ Ветра";
            case "huitzilopochtli" -> "Солнечный Щит Колибри"; case "tezcatlipoca" -> "Дымящееся Зеркало";
            case "tlaloc" -> "Маска Небесного Дождя"; case "marduk" -> "Печать Победителя Хаоса";
            case "ishtar" -> "Звезда Любви и Войны"; case "enki" -> "Чаша Первозданных Вод";
            case "shamash" -> "Солнечная Печать Суда"; case "maui" -> "Крюк Великого Рыбака";
            case "pele" -> "Вулканическое Сердце"; case "tangaroa" -> "Раковина Океанского Владыки";
            case "tane" -> "Семя Мирового Древа";
            default -> fallback;
        };
        return title + " • " + deityName;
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
