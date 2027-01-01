package com.worldsbeyond.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * World-wide optional story catalogue. Stories are discovered and started independently
 * in the ordinary infinite world; legacy player progress keys are migrated when read.
 */
public final class AdditionalStoryCatalog {
    public enum Difficulty { EASY, MEDIUM, HARD, VERY_HARD }
    public enum StoryType { SURVIVORS, MONSTER_HUNT, DARK_CULT, DUNGEON, CIVILIZATION, DIVINE_TRIAL }

    public record Story(String id, Difficulty difficulty, StoryType type, String title,
                        String description, String objective, String reward) {}

    private static final List<Story> ALL_STORIES;
    private static final Map<String, Story> BY_ID;

    static {
        List<Story> stories = new ArrayList<>();
        Map<String, Story> byId = new LinkedHashMap<>();
        for (int chapter = 1; chapter <= 100; chapter++) {
            for (Story story : createStorySet(chapter)) {
                stories.add(story);
                if (byId.putIfAbsent(story.id(), story) != null) {
                    throw new IllegalStateException("Duplicate additional story ID: " + story.id());
                }
            }
        }
        ALL_STORIES = List.copyOf(stories);
        BY_ID = Map.copyOf(byId);
    }

    private AdditionalStoryCatalog() {}

    public static List<Story> all() {
        return ALL_STORIES;
    }

    private static List<Story> createStorySet(int chapter) {
        String region = regionName(chapter);
        List<Story> stories = new ArrayList<>();
        stories.add(new Story(id(chapter, Difficulty.EASY), Difficulty.EASY, StoryType.SURVIVORS,
            "Следы " + region, "Найди забытые свидетельства забытого поселения.",
            "Исследовать случайно расположенное место, найти три улики и передать их хранителю.",
            "Бронзовые монеты, материалы и опыт ранга."));
        stories.add(new Story(id(chapter, Difficulty.MEDIUM), Difficulty.MEDIUM, StoryType.MONSTER_HUNT,
            "Испытание " + region, "Помоги обитателям этих земель справиться с угрозой, скрытой в окрестных землях.",
            "Найти персонажа, выполнить цепочку поручений и победить охраняющего логово противника.",
            "Серебряные монеты, редкие материалы и благосклонность бога."));
        stories.add(new Story(id(chapter, Difficulty.HARD), Difficulty.HARD, StoryType.DUNGEON,
            "Тайна " + region, "Раскрой опасную тайну, следы которой спрятаны в особой сюжетной структуре.",
            "Отыскать руины, решить загадки, пройти подземную часть и победить сильного противника.",
            "Золотые монеты и шанс получить редкую книгу талантов или артефакт."));

        if (chapter % 10 == 5) {
            stories.add(new Story(chapter + "_forgotten_archive", Difficulty.HARD, StoryType.CIVILIZATION,
                "Забытый архив " + region, "История пропавших исследователей о пропавших исследователях и запечатанном архиве.",
                "Найти архивную структуру, восстановить записи и защитить найденные сведения.",
                "Редкие материалы, серебряные и золотые монеты, уникальная запись для Атласа."));
        } else if (chapter % 10 == 0) {
            stories.add(new Story(chapter + "_milestone_trial", Difficulty.HARD, StoryType.DIVINE_TRIAL,
                "Испытание рубежа " + region, "Скрытое испытание, связанное с историей древнего рубежа.",
                "Найти древнее испытательное сооружение, активировать его механизмы и одолеть хранителя.",
                "Особая эссенция, редкие материалы и высокая награда ранга."));
            stories.add(new Story(chapter + "_legacy", Difficulty.VERY_HARD, StoryType.DARK_CULT,
                "Наследие " + region, "Самая опасная дополнительная история этого рубежа. Она не обязательна для основного прохождения.",
                "Отыскать секретное святилище, пройти несколько испытаний и победить уникального противника.",
                "Легендарная награда, редкая книга навыков и особый трофей."));
        }
        return List.copyOf(stories);
    }

    public static String locationHint(Story story) {
        return switch (story.type()) {
            case SURVIVORS -> "у заброшенных домов, сторожек и старых дорог";
            case MONSTER_HUNT -> "в логовах существ и на опасных тропах";
            case DARK_CULT -> "в скрытых святилищах и подземных убежищах";
            case DUNGEON -> "в руинах, пещерах и древних сооружениях";
            case CIVILIZATION -> "в забытых поселениях и архивах";
            case DIVINE_TRIAL -> "в древних местах силы и испытательных залах";
        };
    }

    public static Story byId(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static int totalStories() {
        return BY_ID.size();
    }

    public static String id(int chapter, Difficulty difficulty) {
        return "world_story_" + chapter + "_" + difficulty.name().toLowerCase(Locale.ROOT);
    }

    private static String regionName(int chapter) {
        if (chapter <= 10) return "Древнего леса";
        if (chapter <= 20) return "Песчаного царства";
        if (chapter <= 30) return "Ледяных земель";
        if (chapter <= 40) return "Зелёных островов";
        if (chapter <= 50) return "Земель фракций";
        if (chapter <= 60) return "Подземного мира";
        if (chapter <= 70) return "Опасных континентов";
        if (chapter <= 80) return "Охотников на чудовищ";
        if (chapter <= 90) return "Разлома миров";
        if (chapter <= 99) return "Забытых земель";
        return "Древнего Архитектора";
    }
}
