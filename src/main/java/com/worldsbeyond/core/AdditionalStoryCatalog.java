package com.worldsbeyond.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * Floor-specific optional story catalogue.
 * Regular floors have 3 stories, content-rich floors ending in 5 have 4,
 * and milestone floors ending in 0 have 5.
 */
public final class AdditionalStoryCatalog {
    public enum Difficulty { EASY, MEDIUM, HARD, VERY_HARD }
    public enum StoryType { SURVIVORS, MONSTER_HUNT, DARK_CULT, DUNGEON, CIVILIZATION, DIVINE_TRIAL }

    public record Story(String id, int floor, Difficulty difficulty, StoryType type, String title,
                        String description, String objective, String reward) {}

    private static final List<List<Story>> BY_FLOOR;
    private static final Map<String, Story> BY_ID;

    static {
        List<List<Story>> floors = new ArrayList<>(100);
        Map<String, Story> byId = new LinkedHashMap<>();
        for (int floor = 1; floor <= 100; floor++) {
            List<Story> floorStories = createFloor(floor);
            floors.add(floorStories);
            for (Story story : floorStories) {
                if (byId.putIfAbsent(story.id(), story) != null) {
                    throw new IllegalStateException("Duplicate additional story ID: " + story.id());
                }
            }
        }
        BY_FLOOR = List.copyOf(floors);
        BY_ID = Map.copyOf(byId);
    }

    private AdditionalStoryCatalog() {}

    public static List<Story> forFloor(int floor) {
        int safeFloor = Math.max(1, Math.min(100, floor));
        return BY_FLOOR.get(safeFloor - 1);
    }

    private static List<Story> createFloor(int safeFloor) {
        String region = regionName(safeFloor);
        List<Story> stories = new ArrayList<>();
        stories.add(new Story(id(safeFloor, Difficulty.EASY), safeFloor, Difficulty.EASY, StoryType.SURVIVORS,
            "Следы " + region, "Найди забытые свидетельства прошлого этого этажа.",
            "Исследовать случайно расположенное место, найти три улики и передать их хранителю.",
            "Бронзовые монеты, материалы и опыт ранга."));
        stories.add(new Story(id(safeFloor, Difficulty.MEDIUM), safeFloor, Difficulty.MEDIUM, StoryType.MONSTER_HUNT,
            "Испытание " + region, "Помоги обитателям этажа справиться с угрозой, скрытой среди местных земель.",
            "Найти персонажа, выполнить цепочку поручений и победить охраняющего логово противника.",
            "Серебряные монеты, редкие материалы и благосклонность бога."));
        stories.add(new Story(id(safeFloor, Difficulty.HARD), safeFloor, Difficulty.HARD, StoryType.DUNGEON,
            "Тайна " + region, "Раскрой опасную тайну, следы которой спрятаны в особой сюжетной структуре.",
            "Отыскать руины, решить загадки, пройти подземную часть и победить сильного противника.",
            "Золотые монеты и шанс получить редкую книгу талантов или артефакт."));

        if (safeFloor % 10 == 5) {
            stories.add(new Story(safeFloor + "_forgotten_archive", safeFloor, Difficulty.HARD, StoryType.CIVILIZATION,
                "Забытый архив " + region, "Особая история этого этажа о пропавших исследователях и запечатанном архиве.",
                "Найти архивную структуру, восстановить записи и защитить найденные сведения.",
                "Редкие материалы, серебряные и золотые монеты, уникальная запись для Атласа."));
        } else if (safeFloor % 10 == 0) {
            stories.add(new Story(safeFloor + "_milestone_trial", safeFloor, Difficulty.HARD, StoryType.DIVINE_TRIAL,
                "Испытание рубежа " + region, "Скрытое испытание, связанное с историей десятого этажа рубежа.",
                "Найти древнее испытательное сооружение, активировать его механизмы и одолеть хранителя.",
                "Особая эссенция, редкие материалы и высокая награда ранга."));
            stories.add(new Story(safeFloor + "_legacy", safeFloor, Difficulty.VERY_HARD, StoryType.DARK_CULT,
                "Наследие " + region, "Самая опасная дополнительная история этого рубежа. Она не обязательна для основного прохождения.",
                "Отыскать секретное святилище, пройти несколько испытаний и победить уникального противника.",
                "Легендарная награда, редкая книга навыков и особый трофей."));
        }
        return List.copyOf(stories);
    }

    public static String locationHint(Story story) {
        int floor = story.floor();
        if (floor <= 10) return "в лесах, у старых сторожек и среди горных троп";
        if (floor <= 20) return "в каньонах, пустынных руинах и погребённых храмах";
        if (floor <= 30) return "в ледяных пещерах, снежных перевалах и заброшенных лагерях";
        if (floor <= 40) return "на островах, в джунглях и возле древних храмов";
        if (floor <= 50) return "в крепостях фракций, катакомбах и культовых убежищах";
        if (floor <= 60) return "в глубоких пещерах, подземных городах и шахтах";
        if (floor <= 70) return "на опасных континентах, у вулканов и в логовах";
        if (floor <= 80) return "в логовах чудовищ и на забытых охотничьих аренах";
        if (floor <= 90) return "у пространственных разломов и искажённых руин";
        if (floor <= 99) return "в легендарных святилищах и испытательных комплексах";
        return "в скрытых залах и структурах Первого Архитектора";
    }

    public static Story byId(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static int totalStories() {
        return BY_ID.size();
    }

    public static String id(int floor, Difficulty difficulty) {
        return "floor_" + floor + "_" + difficulty.name().toLowerCase(Locale.ROOT);
    }

    private static String regionName(int floor) {
        if (floor <= 10) return "Древнего леса";
        if (floor <= 20) return "Песчаного царства";
        if (floor <= 30) return "Ледяных земель";
        if (floor <= 40) return "Зелёных островов";
        if (floor <= 50) return "Земель фракций";
        if (floor <= 60) return "Подземного мира";
        if (floor <= 70) return "Опасных континентов";
        if (floor <= 80) return "Охотников на чудовищ";
        if (floor <= 90) return "Разлома миров";
        if (floor <= 99) return "Легендарных испытаний";
        return "Первого Архитектора";
    }
}
