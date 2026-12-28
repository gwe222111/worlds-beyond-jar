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

        title("hundredth_ascendant", "Восшедший на сотый этаж",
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
            "Несколько историй уже стали частью твоей собственной летописи.",
            "Завершить 3 дополнительные истории.", Rarity.EPIC,
            player -> AdditionalStoryProgress.completedCount(player) >= 3),

        title("story_legend", "Хранитель преданий",
            "Твои подвиги превратились в легенды, достойные отдельной главы.",
            "Завершить 10 дополнительных историй.", Rarity.LEGENDARY,
            player -> AdditionalStoryProgress.completedCount(player) >= 10),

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
