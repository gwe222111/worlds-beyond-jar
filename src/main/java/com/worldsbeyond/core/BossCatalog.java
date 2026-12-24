package com.worldsbeyond.core;

import java.util.List;

/**
 * Boss design catalogue. Entries marked CONCEPT are not spawned yet.
 * Mod entity registry IDs must be confirmed from the exact installed JARs first.
 */
public final class BossCatalog {
    public enum Kind { MOD_BOSS, ICE_AND_FIRE_MINI_BOSS_CONCEPT, UNIQUE_BOSS, FINAL_BOSS }

    public record Boss(String id, String name, int floor, String sourceMod,
                       String location, Kind kind, String status) {}

    private static final List<Boss> BOSSES = List.of(
        new Boss("floor10_forest_guardian", "Страж Древнего Леса", 10, "Worlds Beyond", "Древняя лесная арена", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor20_buried_king", "Погребённый Царь", 20, "Worlds Beyond", "Гробница в каньоне", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor30_ice_heart", "Ледяное Сердце", 30, "Worlds Beyond", "Ледяная цитадель", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor40_jungle_lord", "Владыка Зарослей", 40, "Worlds Beyond", "Затерянный храм джунглей", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor50_cult_executioner", "Палач Культа", 50, "Worlds Beyond", "Крепость фракции", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor60_deep_colossus", "Глубинный Колосс", 60, "Worlds Beyond", "Подземная бездна", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor70_ash_stormcaller", "Буревестник Пепла", 70, "Worlds Beyond", "Пепельный континент", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor80_riftbreaker", "Разломщик", 80, "Worlds Beyond", "Арена разлома", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor90_archon", "Архонт Ста Этажей", 90, "Worlds Beyond", "Легендарная башня", Kind.UNIQUE_BOSS, "CONCEPT"),
        new Boss("floor100_first_architect", "Первый Архитектор", 100, "Worlds Beyond", "Финальная арена", Kind.FINAL_BOSS, "CONCEPT"),

        new Boss("iaf_dragon_nest_guardian", "Дракон-страж гнезда", 12, "Ice and Fire", "Драконье гнездо", Kind.ICE_AND_FIRE_MINI_BOSS_CONCEPT, "CUSTOM_VARIANT_REQUIRED"),
        new Boss("iaf_ancient_cyclops", "Древний циклоп", 14, "Ice and Fire", "Пещера циклопов", Kind.ICE_AND_FIRE_MINI_BOSS_CONCEPT, "CUSTOM_VARIANT_REQUIRED"),
        new Boss("iaf_myrmex_queen_guard", "Королева-страж муравьёв", 16, "Ice and Fire", "Мирмекс-улей", Kind.ICE_AND_FIRE_MINI_BOSS_CONCEPT, "CUSTOM_VARIANT_REQUIRED"),
        new Boss("iaf_siren_matriarch", "Матриарх сирен", 18, "Ice and Fire", "Прибрежные руины", Kind.ICE_AND_FIRE_MINI_BOSS_CONCEPT, "CUSTOM_VARIANT_REQUIRED"),
        new Boss("iaf_dread_lich", "Дредд-Лич", 19, "Ice and Fire", "Затонувшая гробница", Kind.MOD_BOSS, "REGISTRY_ID_PENDING")
    );

    private BossCatalog() {}

    public static List<Boss> all() {
        return BOSSES;
    }

    public static List<Boss> forFloor(int floor) {
        return BOSSES.stream().filter(b -> b.floor() == floor).toList();
    }

    public static Boss byId(String id) {
        return BOSSES.stream().filter(b -> b.id().equals(id)).findFirst().orElse(null);
    }

    public static String describe() {
        StringBuilder text = new StringBuilder("Каталог боссов Worlds Beyond:");
        for (Boss boss : BOSSES) {
            text.append("\nЭтаж ").append(boss.floor()).append(" — ")
                .append(boss.name()).append(" [").append(boss.sourceMod()).append("; ")
                .append(boss.status()).append("]");
        }
        return text.toString();
    }
}
