package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.Predicate;

/** Server-owned title definitions. The catalogue itself is safe to display on the client. */
public final class TitleCatalog {
    public enum Rarity {
        COMMON("Обычный", 0xA7A7A7),
        UNCOMMON("Необычный", 0x55B65B),
        RARE("Редкий", 0x4C8FD9),
        EPIC("Эпический", 0xA66AE0),
        LEGENDARY("Легендарный", 0xE2A83B),
        MYTHIC("Мифический", 0xE66AAE);

        private final String displayName;
        private final int color;

        Rarity(String displayName, int color) {
            this.displayName = displayName;
            this.color = color;
        }

        public String displayName() { return displayName; }
        public int color() { return color; }
    }

    public record Title(String id, String name, String description, String requirement,
                        Rarity rarity, Predicate<ServerPlayer> unlockCondition) {}

    private static final List<Title> TITLES = List.of(
        title("first_steps", "Начинающий странник",
            "Ты сделал первые шаги за пределами привычного мира.",
            "Открыть доступ к первому этажу.", Rarity.COMMON,
            player -> FloorProgress.getHighestUnlocked(player) >= 1),

        title("woodland_vanguard", "Страж древнего леса",
            "Преодолей первые испытания Дальних миров.",
            "Открыть 5-й этаж.", Rarity.UNCOMMON,
            player -> FloorProgress.getHighestUnlocked(player) >= 5),

        title("first_bastion", "Покоритель рубежа",
            "Первый большой рубеж больше не кажется недостижимым.",
            "Открыть 10-й этаж.", Rarity.RARE,
            player -> FloorProgress.getHighestUnlocked(player) >= 10),

        title("quarterway_pioneer", "Идущий сквозь миры",
            "Ты прошёл четверть пути через Башню миров.",
            "Открыть 25-й этаж.", Rarity.RARE,
            player -> FloorProgress.getHighestUnlocked(player) >= 25),

        title("halfway_pioneer", "Путник половины пути",
            "Половина пути позади. Впереди ждут ещё более опасные земли.",
            "Открыть 50-й этаж.", Rarity.EPIC,
            player -> FloorProgress.getHighestUnlocked(player) >= 50),

        title("hundredth_ascendant", "Взошедший на сотый этаж",
            "Ты достиг вершины ста этажей.",
            "Открыть 100-й этаж.", Rarity.LEGENDARY,
            player -> FloorProgress.getHighestUnlocked(player) >= 100),

        title("cartographer", "Картограф неизведанного",
            "Твои карты хранят множество открытых мест.",
            "Открыть 10 отметок в Атласе.", Rarity.UNCOMMON,
            player -> AtlasDiscovery.discovered(player).size() >= 10),

        title("boss_hunter", "Охотник на исполинов",
            "Ты обнаружил место, где обитает один из главных противников.",
            "Обнаружить арену босса.", Rarity.RARE,
            player -> AtlasDiscovery.discovered(player).stream()
                .anyMatch(marker -> marker.kind() != null && marker.kind().contains("BOSS"))),

        title("story_seeker", "Искатель историй",
            "Ты начал распутывать одну из дополнительных историй этажей.",
            "Начать хотя бы одну дополнительную историю.", Rarity.UNCOMMON,
            player -> AdditionalStoryProgress.startedCount(player) >= 1),

        title("story_chronicler", "Летописец странствий",
            "Ты начал собирать истории разных этажей в собственную летопись.",
            "Начать 3 дополнительные истории.", Rarity.EPIC,
            player -> AdditionalStoryProgress.startedCount(player) >= 3),

        title("story_legend", "Хранитель преданий",
            "Ты открыл множество историй и собрал немало следов прошлого.",
            "Начать 10 дополнительных историй.", Rarity.LEGENDARY,
            player -> AdditionalStoryProgress.startedCount(player) >= 10),

        title("divine_chosen", "Избранный божеством",
            "Божество признало тебя своим последователем.",
            "Выбрать божественного покровителя.", Rarity.RARE,
            DivineProgress::hasPatron),

        title("relic_awakened", "Пробудивший реликвию",
            "Твоя связь с покровителем пробудила силу его реликвии.",
            "Достичь 5-го уровня Божественного пути.", Rarity.EPIC,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 5),

        title("divine_core", "Сердцевина силы",
            "Божественная энергия стала частью твоего существа.",
            "Достичь 108-го уровня Божественного пути.", Rarity.LEGENDARY,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 108),

        title("divine_avatar", "Аватар покровителя",
            "Твоя сила приблизилась к воплощению воли божества.",
            "Достичь 211-го уровня Божественного пути.", Rarity.LEGENDARY,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 211),

        title("divine_perfection", "Божественное совершенство",
            "Ты достиг высшей ступени пути своего покровителя.",
            "Достичь 364-го уровня Божественного пути.", Rarity.MYTHIC,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 364)

        title("floor_20_conqueror", "Покоритель песчаного рубежа",
            "Ты преодолел второй великий рубеж Башни.", "Открыть 20-й этаж.", Rarity.EPIC,
            player -> FloorProgress.getHighestUnlocked(player) >= 20),

        title("floor_30_veteran", "Закалённый глубинами",
            "Опасности тридцатого этажа стали частью твоего пути.", "Открыть 30-й этаж.", Rarity.EPIC,
            player -> FloorProgress.getHighestUnlocked(player) >= 30),

        title("floor_40_champion", "Чемпион четвёртого рубежа",
            "Ты доказал силу на четвёртом десятке этажей.", "Открыть 40-й этаж.", Rarity.LEGENDARY,
            player -> FloorProgress.getHighestUnlocked(player) >= 40),

        title("floor_60_wanderer", "Странник запределья",
            "Ты прошёл большую часть испытаний Башни.", "Открыть 60-й этаж.", Rarity.LEGENDARY,
            player -> FloorProgress.getHighestUnlocked(player) >= 60),

        title("floor_80_worldbreaker", "Сокрушитель миров",
            "Даже самые опасные миры не остановили тебя.", "Открыть 80-й этаж.", Rarity.MYTHIC,
            player -> FloorProgress.getHighestUnlocked(player) >= 80),

        title("floor_90_last_guardian", "Страж последнего рубежа",
            "До вершины остался всего один великий шаг.", "Открыть 90-й этаж.", Rarity.MYTHIC,
            player -> FloorProgress.getHighestUnlocked(player) >= 90),

        title("floor_100_true_ascendant", "Истинный вознесённый",
            "Ты завершил восхождение по всем ста этажам.", "Открыть 100-й этаж.", Rarity.MYTHIC,
            player -> FloorProgress.getHighestUnlocked(player) >= 100),

        title("atlas_scout", "Следопыт неизведанного",
            "Ты научился замечать даже далёкие ориентиры.", "Открыть 5 отметок в Атласе.", Rarity.COMMON,
            player -> AtlasDiscovery.discovered(player).size() >= 5),

        title("atlas_master", "Мастер картографии",
            "Твоя карта стала настоящим путеводителем.", "Открыть 25 отметок в Атласе.", Rarity.EPIC,
            player -> AtlasDiscovery.discovered(player).size() >= 25),

        title("atlas_legend", "Глаз семи горизонтов",
            "Почти ни один уголок известных миров не скрыт от тебя.", "Открыть 50 отметок в Атласе.", Rarity.LEGENDARY,
            player -> AtlasDiscovery.discovered(player).size() >= 50),

        title("boss_slayer", "Разрушитель чудовищ",
            "Ты нашёл следы нескольких великих противников.", "Обнаружить 3 отметки боссов в Атласе.", Rarity.EPIC,
            player -> AtlasDiscovery.discovered(player).stream()
                .filter(marker -> marker.kind() != null && marker.kind().contains("BOSS")).count() >= 3),

        title("boss_legend", "Гроза титанов",
            "Даже легендарные чудовища стали частью твоей истории.", "Обнаружить 7 отметок боссов в Атласе.", Rarity.LEGENDARY,
            player -> AtlasDiscovery.discovered(player).stream()
                .filter(marker -> marker.kind() != null && marker.kind().contains("BOSS")).count() >= 7),

        title("story_completion_1", "Завершённая глава",
            "Одна история получила достойный финал.", "Завершить дополнительную историю.", Rarity.RARE,
            player -> AdditionalStoryProgress.completedCount(player) >= 1),

        title("story_completion_5", "Собиратель судеб",
            "Пять историй навсегда вписаны в твою летопись.", "Завершить 5 дополнительных историй.", Rarity.EPIC,
            player -> AdditionalStoryProgress.completedCount(player) >= 5),

        title("story_completion_15", "Великий летописец",
            "Ты сохранил память о множестве судеб.", "Завершить 15 дополнительных историй.", Rarity.LEGENDARY,
            player -> AdditionalStoryProgress.completedCount(player) >= 15),

        title("rank_c", "Признанный искатель",
            "Гильдия признала твои первые серьёзные заслуги.", "Достичь ранга C.", Rarity.UNCOMMON,
            player -> PlayerQuestProgress.getRankIndex(PlayerQuestProgress.getRank(player)) >= PlayerQuestProgress.getRankIndex("C")),

        title("rank_a", "Элита гильдии",
            "Твоё имя известно среди лучших искателей.", "Достичь ранга A.", Rarity.EPIC,
            player -> PlayerQuestProgress.getRankIndex(PlayerQuestProgress.getRank(player)) >= PlayerQuestProgress.getRankIndex("A")),

        title("rank_s", "Герой гильдии",
            "Ты стал примером для всех искателей.", "Достичь ранга S.", Rarity.LEGENDARY,
            player -> PlayerQuestProgress.getRankIndex(PlayerQuestProgress.getRank(player)) >= PlayerQuestProgress.getRankIndex("S")),

        title("rank_w", "Легенда ста этажей",
            "Твой ранг достиг предела признания гильдии.", "Достичь максимального ранга W.", Rarity.MYTHIC,
            player -> PlayerQuestProgress.getRankIndex(PlayerQuestProgress.getRank(player)) >= PlayerQuestProgress.getRankIndex("W")),

        title("strength_adept", "Несокрушимая мощь",
            "Твоё тело привыкло к тяжести великих испытаний.", "Развить Силу до 50.", Rarity.RARE,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getAttributeValue(player, DivineProgress.Attribute.STRENGTH) >= 50),

        title("physique_adept", "Оплот жизни",
            "Твоя стойкость стала надёжной защитой.", "Развить Телосложение до 50.", Rarity.RARE,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getAttributeValue(player, DivineProgress.Attribute.PHYSIQUE) >= 50),

        title("agility_adept", "Тень на ветру",
            "Твои движения стали почти неуловимыми.", "Развить Ловкость до 50.", Rarity.RARE,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getAttributeValue(player, DivineProgress.Attribute.AGILITY) >= 50),

        title("intellect_adept", "Мудрец древних знаний",
            "Ты научился направлять силу разума.", "Развить Интеллект до 50.", Rarity.RARE,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getAttributeValue(player, DivineProgress.Attribute.INTELLIGENCE) >= 50),

        title("memory_adept", "Хранитель памяти",
            "Ни один важный урок не исчезает бесследно.", "Развить Память до 50.", Rarity.EPIC,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getAttributeValue(player, DivineProgress.Attribute.MEMORY) >= 50),

        title("charisma_adept", "Голос союзников",
            "Твоё присутствие укрепляет веру окружающих.", "Развить Харизму до 50.", Rarity.EPIC,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getAttributeValue(player, DivineProgress.Attribute.CHARISMA) >= 50),

        title("energy_adept", "Источник энергии",
            "Внутренний резерв почти не знает границ.", "Развить Энергию до 50.", Rarity.EPIC,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getAttributeValue(player, DivineProgress.Attribute.ENERGY) >= 50),

        title("adventure_adept", "Покоритель неизвестного",
            "Любопытство ведёт тебя дальше страха.", "Развить Авантюризм до 50.", Rarity.EPIC,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getAttributeValue(player, DivineProgress.Attribute.ADVENTURE) >= 50),

        title("divine_awakening", "Первое сияние",
            "Твой покровитель впервые ответил на зов.", "Достичь 12-го уровня Божественного пути.", Rarity.EPIC,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 12),

        title("divine_transcendent", "За гранью смертного",
            "Божественный путь изменил саму твою сущность.", "Достичь 313-го уровня Божественного пути.", Rarity.MYTHIC,
            player -> DivineProgress.hasPatron(player) && DivineProgress.getPathLevel(player) >= 313)

    );

    private TitleCatalog() {}

    private static Title title(String id, String name, String description, String requirement,
                               Rarity rarity, Predicate<ServerPlayer> condition) {
        return new Title(id, name, description, requirement, rarity, condition);
    }

    public static List<Title> all() {
        return TITLES;
    }

    public static Title byId(String id) {
        if (id == null || id.isBlank()) return null;
        return TITLES.stream().filter(title -> title.id().equals(id)).findFirst().orElse(null);
    }
}
