package com.worldsbeyond.core;

import java.util.ArrayList;
import java.util.List;

/** Three optional side stories for every floor. Story content is authored per floor zone. */
public final class AdditionalStoryCatalog {
    public enum Difficulty { EASY, MEDIUM, HARD }

    public record Story(String id, int floor, Difficulty difficulty, String title,
                        String description, String objective, String reward) {}

    private AdditionalStoryCatalog() {}

    public static List<Story> forFloor(int floor) {
        int safeFloor = Math.max(1, Math.min(100, floor));
        String region = regionName(safeFloor);
        return List.of(
            new Story(id(safeFloor, Difficulty.EASY), safeFloor, Difficulty.EASY,
                "Следы " + region, "Найди забытые свидетельства прошлого этого этажа.",
                "Исследовать отмеченное место и собрать подсказки.",
                "Бронзовые монеты, материалы и опыт ранга."),
            new Story(id(safeFloor, Difficulty.MEDIUM), safeFloor, Difficulty.MEDIUM,
                "Испытание " + region, "Помоги местным обитателям справиться с опасностью.",
                "Пройти цепочку испытаний и победить мини-босса.",
                "Серебряные монеты, редкие материалы и благосклонность бога."),
            new Story(id(safeFloor, Difficulty.HARD), safeFloor, Difficulty.HARD,
                "Тайна " + region, "Раскрой скрытую угрозу, о которой умалчивают жители этажа.",
                "Завершить сложную цепочку заданий и победить сильного противника.",
                "Золотые монеты и шанс получить редкую книгу талантов или артефакт.")
        );
    }

    public static Story byId(String id) {
        if (id == null) return null;
        for (int floor = 1; floor <= 100; floor++) {
            for (Story story : forFloor(floor)) if (story.id().equals(id)) return story;
        }
        return null;
    }

    public static String id(int floor, Difficulty difficulty) {
        return "floor_" + floor + "_" + difficulty.name().toLowerCase();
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
