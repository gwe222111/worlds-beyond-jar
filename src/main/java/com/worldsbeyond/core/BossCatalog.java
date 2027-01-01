package com.worldsbeyond.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main boss plan for all 100 floors.
 *
 * This is authoritative campaign metadata. UNIQUE_BOSS and FINAL_BOSS entries
 * are design records, not registered custom entity types yet. MOD_BOSS entries
 * are integration targets; exact registry IDs are intentionally not guessed.
 */
public final class BossCatalog {
    public enum Kind { MOD_BOSS, UNIQUE_BOSS, FINAL_BOSS }

    public record Boss(String id, String name, int floor, String sourceMod,
                       String location, Kind kind, String status,
                       int health, int attackDamage, int phases) {}

    private static Boss unique(String id, String name, int floor, String location) {
        return new Boss(id, name, floor, "Worlds Beyond", location,
            floor == 100 ? Kind.FINAL_BOSS : Kind.UNIQUE_BOSS, "DESIGN_ONLY",
            suggestedHealth(floor), suggestedDamage(floor), floor == 100 ? 4 : (floor % 10 == 0 ? 3 : 1));
    }

    private static Boss mod(String id, String name, int floor, String source,
                            String location) {
        return new Boss(id, name, floor, source, location, Kind.MOD_BOSS,
            "REGISTRY_ID_AND_VERSION_CHECK_REQUIRED",
            suggestedHealth(floor), suggestedDamage(floor), 1);
    }

    private static final List<Boss> BOSSES = List.of(
        mod("floor01_starlit_crusher", "Звёздный Крушитель", 1, "Blue Skies", "Заросшее лесное святилище"),
        unique("floor02_stone_crusher", "Каменный крушитель", 2, "Горная руина"),
        unique("floor03_spider_matriarch", "Матриарх пауков", 3, "Паучья пещера"),
        unique("floor04_woodland_hunter", "Древесный охотник", 4, "Древняя роща"),
        unique("floor05_mountain_wyvern", "Горный виверн", 5, "Горное гнездо"),
        unique("floor06_swamp_king", "Король болотных тварей", 6, "Болотное логово"),
        unique("floor07_ironhide_giant", "Железнокожий великан", 7, "Горная крепость"),
        unique("floor08_storm_spirit", "Дух грозы", 8, "Грозовое святилище"),
        mod("floor09_ferrous_wroughtnaut", "Феррус Воутнаут", 9, "Mowzie's Mobs", "Подземное святилище"),
        unique("floor10_forest_guardian", "Страж Древнего Леса", 10, "Древняя лесная арена"),

        unique("floor11_sand_scorpion", "Песчаный скорпион", 11, "Песчаное логово"),
        unique("floor12_tomb_guardian", "Страж забытой гробницы", 12, "Древняя гробница"),
        unique("floor13_desert_cyclops", "Пустынный циклоп", 13, "Каменный карьер"),
        unique("floor14_sand_witch", "Песчаная ведьма", 14, "Проклятое святилище"),
        unique("floor15_dune_devourer", "Пожиратель дюн", 15, "Песчаная впадина"),
        unique("floor16_cursed_knight", "Проклятый рыцарь", 16, "Разрушенная крепость"),
        unique("floor17_golden_sphinx", "Золотой сфинкс", 17, "Храм загадок"),
        mod("floor18_desert_dragon", "Дракон пустошей", 18, "Ice and Fire", "Драконье гнездо"),
        unique("floor19_royal_tomb_guardian", "Страж царской гробницы", 19, "Царская гробница"),
        unique("floor20_buried_king", "Погребённый Царь", 20, "Тронный зал под пирамидой"),

        unique("floor21_frost_wolf", "Ледяной волкожор", 21, "Снежное логово"),
        unique("floor22_frost_troll", "Морозный тролль", 22, "Ледяная долина"),
        unique("floor23_snow_spider_queen", "Королева снежных пауков", 23, "Ледяная пещера"),
        unique("floor24_ice_golem", "Ледяной голем", 24, "Замёрзшее святилище"),
        mod("floor25_yeti", "Снежный йети", 25, "Block Factory's Bosses", "Горное логово"),
        unique("floor26_frozen_knight", "Замёрзший рыцарь", 26, "Ледяная крепость"),
        unique("floor27_ice_cave_master", "Хозяин ледяной пещеры", 27, "Подземная ледяная арена"),
        mod("floor28_ice_dragon", "Морозный дракон", 28, "Ice and Fire", "Ледяное гнездо"),
        mod("floor29_frostmaw", "Фростмау", 29, "Mowzie's Mobs", "Ледяное плато"),
        unique("floor30_ice_heart", "Ледяное Сердце", 30, "Ледяная цитадель"),

        unique("floor31_vine_king", "Король хищных лиан", 31, "Заросший храм"),
        unique("floor32_venom_basilisk", "Ядовитый василиск", 32, "Змеиные руины"),
        unique("floor33_ancient_armadillo", "Древний панцирник", 33, "Тропический карьер"),
        unique("floor34_sunken_temple_guardian", "Хранитель затонувшего храма", 34, "Подводный храм"),
        unique("floor35_insect_queen", "Королева насекомых", 35, "Гнездо насекомых"),
        unique("floor36_tree_demon", "Древесный демон", 36, "Древняя роща"),
        unique("floor37_lost_city_lord", "Хозяин затерянного города", 37, "Затерянный город"),
        unique("floor38_jungle_stone_beast", "Каменный зверь джунглей", 38, "Храмовая арена"),
        unique("floor39_ancient_lizard", "Древний ящер", 39, "Тропическая пещера"),
        unique("floor40_jungle_lord", "Владыка Зарослей", 40, "Затерянный храм джунглей"),

        unique("floor41_crimson_order_knight", "Рыцарь Багрового ордена", 41, "Крепость ордена"),
        unique("floor42_cursed_monk", "Проклятый монах", 42, "Монастырские катакомбы"),
        unique("floor43_soul_devourer", "Пожиратель душ", 43, "Зал душ"),
        unique("floor44_dungeon_executioner", "Палач подземелья", 44, "Пыточная крепости"),
        unique("floor45_blood_altar_demon", "Демон кровавого алтаря", 45, "Кровавое святилище"),
        unique("floor46_sun_cult_guardian", "Страж солнечного культа", 46, "Храм Солнца"),
        unique("floor47_faceless_commander", "Безликий командир", 47, "Военная цитадель"),
        unique("floor48_cursed_king", "Король проклятых", 48, "Королевские катакомбы"),
        unique("floor49_blood_cult_avatar", "Аватар кровавого культа", 49, "Ритуальная арена"),
        unique("floor50_cult_executioner", "Палач Культа", 50, "Крепость фракции"),

        unique("floor51_stone_devourer", "Каменный пожиратель", 51, "Подземный разлом"),
        unique("floor52_underground_hunter", "Подземный охотник", 52, "Тёмная пещера"),
        unique("floor53_crystal_guardian", "Кристаллический страж", 53, "Кристальная шахта"),
        unique("floor54_deep_spider", "Глубинный паук", 54, "Паучья бездна"),
        unique("floor55_abandoned_mine_master", "Хозяин заброшенной шахты", 55, "Заброшенная шахта"),
        unique("floor56_deep_golem", "Древний голем глубин", 56, "Подземное святилище"),
        unique("floor57_abyss_devourer", "Бездна — пожиратель", 57, "Бездна"),
        mod("floor58_leviathan", "Подземный левиафан", 58, "L_Ender's Cataclysm", "Затопленная пещера"),
        unique("floor59_lost_city_keeper", "Хранитель исчезнувшего города", 59, "Подземный город"),
        unique("floor60_deep_colossus", "Глубинный Колосс", 60, "Подземная бездна"),

        unique("floor61_ash_beast", "Пепельный зверь", 61, "Пепельные пустоши"),
        unique("floor62_volcanic_golem", "Вулканический голем", 62, "Вулканическая арена"),
        unique("floor63_lava_insect_queen", "Королева лавовых насекомых", 63, "Лавовое гнездо"),
        unique("floor64_storm_devourer", "Пожиратель бурь", 64, "Штормовое плато"),
        mod("floor65_fire_dragon", "Древний огненный дракон", 65, "Ice and Fire", "Огненное гнездо"),
        unique("floor66_molten_titan", "Титан раскалённых земель", 66, "Раскалённая арена"),
        unique("floor67_fallen_sky_guardian", "Падший страж небес", 67, "Небесные руины"),
        unique("floor68_volcano_lord", "Владыка вулкана", 68, "Кратер вулкана"),
        unique("floor69_ash_phoenix", "Пепельный феникс", 69, "Пепельное святилище"),
        unique("floor70_ash_stormcaller", "Буревестник Пепла", 70, "Пепельный континент"),

        unique("floor71_ancient_land_hunter", "Охотник древних земель", 71, "Охотничьи угодья"),
        unique("floor72_beast_king", "Король чудовищ", 72, "Логово чудовищ"),
        mod("floor73_magnetron", "Магнитрон", 73, "Alex's Caves", "Магнитная пещера"),
        mod("floor74_tremorzilla", "Треморзилла", 74, "Alex's Caves", "Доисторическая долина"),
        unique("floor75_immortal_guardian", "Бессмертный страж", 75, "Зал бессмертия"),
        unique("floor76_rift_leviathan", "Левиафан разлома", 76, "Пространственный разлом"),
        mod("floor77_ancient_dragon", "Древний дракон", 77, "Ice and Fire", "Драконья цитадель"),
        unique("floor78_fortress_breaker", "Разрушитель крепостей", 78, "Крепость испытаний"),
        unique("floor79_dimension_master", "Хозяин измерений", 79, "Арена измерений"),
        unique("floor80_riftbreaker", "Разломщик", 80, "Арена разлома"),

        mod("floor81_ignis", "Усиленный Игнис", 81, "L_Ender's Cataclysm", "Огненная арена"),
        mod("floor82_ancient_remnant", "Древний Ремнант", 82, "L_Ender's Cataclysm", "Древний храм"),
        mod("floor83_tremorzilla", "Треморзилла", 83, "Alex's Caves", "Искажённая долина"),
        mod("floor84_immortal", "Бессмертный", 84, "EEEAB's Mobs", "Зал бессмертных"),
        mod("floor85_maledictus", "Мальедиктус", 85, "L_Ender's Cataclysm", "Проклятая арена"),
        mod("floor86_ice_dragon", "Король ледяных драконов", 86, "Ice and Fire", "Ледяная цитадель"),
        unique("floor87_world_keeper", "Хранитель миров", 87, "Стихийное святилище"),
        unique("floor88_sky_destroyer", "Разрушитель небес", 88, "Парящая крепость"),
        unique("floor89_abyss_archdemon", "Архидемон бездны", 89, "Бездна"),
        unique("floor90_archon", "Архонт Ста Этажей", 90, "Легендарная башня"),

        unique("floor91_seven_worlds_judge", "Судья семи миров", 91, "Зал семи испытаний"),
        unique("floor92_eternity_dragon", "Дракон вечности", 92, "Небесное гнездо"),
        unique("floor93_time_devourer", "Пожиратель времени", 93, "Часовая цитадель"),
        unique("floor94_first_fallen_god", "Первый падший бог", 94, "Падшее святилище"),
        unique("floor95_destruction_titan", "Титан разрушения", 95, "Разрушенный мир"),
        unique("floor96_void_king", "Король пустоты", 96, "Пустотная арена"),
        unique("floor97_last_guardian", "Последний страж", 97, "Последний бастион"),
        unique("floor98_ancient_architect", "Древний архитектор", 98, "Зал архитекторов"),
        unique("floor99_end_herald", "Предвестник конца", 99, "Предфинальная арена"),
        unique("floor100_first_architect", "Первый Архитектор", 100, "Финальная арена Worlds Beyond")
    );

    private record Index(Map<Integer, List<Boss>> byFloor, Map<String, Boss> byId) {}
    private static final Index INDEX = buildIndex();

    private static Index buildIndex() {
        Map<Integer, List<Boss>> grouped = new HashMap<>();
        Map<String, Boss> byId = new HashMap<>();
        for (Boss boss : BOSSES) {
            if (boss.floor() < 1 || boss.floor() > 100) {
                throw new IllegalStateException("Boss floor is outside the campaign: " + boss.id());
            }
            if (byId.putIfAbsent(boss.id(), boss) != null) {
                throw new IllegalStateException("Duplicate boss ID: " + boss.id());
            }
            grouped.computeIfAbsent(boss.floor(), ignored -> new ArrayList<>()).add(boss);
        }
        Map<Integer, List<Boss>> immutableFloors = new HashMap<>();
        for (int floor = 1; floor <= 100; floor++) {
            immutableFloors.put(floor, List.copyOf(grouped.getOrDefault(floor, List.of())));
        }
        return new Index(Map.copyOf(immutableFloors), Map.copyOf(byId));
    }

    private static int suggestedHealth(int floor) {
        if (floor == 100) return 30000;
        if (floor % 10 == 0) return 2200 + (floor / 10 - 1) * 650;
        return 160 + floor * 38;
    }

    private static int suggestedDamage(int floor) {
        if (floor == 100) return 55;
        if (floor % 10 == 0) return 16 + (floor / 10) * 4;
        return 5 + floor / 2;
    }

    private BossCatalog() {}

    public static List<Boss> all() {
        return BOSSES;
    }

    /** Returns the same immutable floor list on every lookup. */
    public static List<Boss> forFloor(int floor) {
        return INDEX.byFloor().getOrDefault(floor, List.of());
    }

    public static Boss byId(String id) {
        return id == null ? null : INDEX.byId().get(id);
    }

    public static String describeFloor(int floor) {
        Boss boss = BOSSES.stream().filter(entry -> entry.floor() == floor).findFirst().orElse(null);
        if (boss == null) return "Для этажа " + floor + " босс не найден.";
        return "Главный босс этажа " + floor + ": " + boss.name()
            + ". Место: " + boss.location()
            + ". Источник: " + boss.sourceMod()
            + ". Предварительные параметры: " + boss.health() + " HP, урон "
            + boss.attackDamage() + ", фаз: " + boss.phases()
            + ". Статус реализации: " + boss.status()
            + ". ID: " + boss.id();
    }

    public static String describe() {
        StringBuilder text = new StringBuilder("Главные боссы Worlds Beyond (100 этажей):");
        for (Boss boss : BOSSES) {
            text.append("\nЭтаж ").append(boss.floor()).append(" — ")
                .append(boss.name()).append(" [").append(boss.sourceMod()).append("; ")
                .append(boss.status()).append("]");
        }
        return text.toString();
    }
}
