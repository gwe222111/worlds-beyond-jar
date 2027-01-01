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
        for (int storySet = 1; storySet <= 100; storySet++) {
            for (Story story : createStorySet(storySet)) {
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

    private static List<Story> createStorySet(int storySet) {
        String region = regionName(storySet);
        List<Story> stories = new ArrayList<>();
        stories.add(new Story(id(storySet, Difficulty.EASY), Difficulty.EASY, StoryType.SURVIVORS,
            "Следы " + region, "Найди забытые свидетельства забытого поселения.",
            "Исследовать случайно расположенное место, найти три улики и передать их хранителю.",
            "Бронзовые монеты, материалы и опыт ранга."));
        stories.add(new Story(id(storySet, Difficulty.MEDIUM), Difficulty.MEDIUM, StoryType.MONSTER_HUNT,
            "Испытание " + region, "Помоги обитателям этих земель справиться с угрозой, скрытой в окрестных землях.",
            "Найти персонажа, выполнить цепочку поручений и победить охраняющего логово противника.",
            "Серебряные монеты, редкие материалы и благосклонность бога."));
        stories.add(new Story(id(storySet, Difficulty.HARD), Difficulty.HARD, StoryType.DUNGEON,
            "Тайна " + region, "Раскрой опасную тайну, следы которой спрятаны в особой сюжетной структуре.",
            "Отыскать руины, решить загадки, пройти подземную часть и победить сильного противника.",
            "Золотые монеты и шанс получить редкую книгу талантов или артефакт."));

        if (storySet % 10 == 5) {
            stories.add(new Story(storySet + "_forgotten_archive", Difficulty.HARD, StoryType.CIVILIZATION,
                "Забытый архив " + region, "История пропавших исследователей о пропавших исследователях и запечатанном архиве.",
                "Найти архивную структуру, восстановить записи и защитить найденные сведения.",
                "Редкие материалы, серебряные и золотые монеты, уникальная запись для Атласа."));
        } else if (storySet % 10 == 0) {
            stories.add(new Story(storySet + "_milestone_trial", Difficulty.HARD, StoryType.DIVINE_TRIAL,
                "Испытание древнего святилища: " + region, "Скрытое испытание, связанное с историей древнего святилища.",
                "Найти древнее испытательное сооружение, активировать его механизмы и одолеть хранителя.",
                "Особая эссенция, редкие материалы и высокая награда ранга."));
            stories.add(new Story(storySet + "_legacy", Difficulty.VERY_HARD, StoryType.DARK_CULT,
                "Наследие " + region, "Самая опасная дополнительная история этой местности. Она не обязательна для исследования мира.",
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

    /** Stable legacy-compatible story key; the numeric segment is an internal ID, not a floor. */
    public static String id(int storySet, Difficulty difficulty) {
        return "world_story_" + storySet + "_" + difficulty.name().toLowerCase(Locale.ROOT);
    }

    private static String regionName(int storySet) {
        String[] regions = {
            "Древнего леса", "Забытых руин", "Зелёных низин", "Горных перевалов",
            "Туманных болот", "Подземных гротов", "Побережья", "Древних храмов",
            "Пепельных пустошей", "Затерянных поселений"
        };
        return regions[Math.floorMod(Integer.hashCode(storySet * 31 + 17), regions.length)];
    }
}
