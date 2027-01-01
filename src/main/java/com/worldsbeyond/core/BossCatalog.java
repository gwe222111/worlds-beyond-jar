package com.worldsbeyond.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * World-wide boss catalogue; threat is a standalone combat difficulty score, not a floor number or progression gate.
 *
 * This is the world boss index. UNIQUE_BOSS and FINAL_BOSS entries
 * are design records, not registered custom entity types yet. MOD_BOSS entries
 * are integration targets; exact registry IDs are intentionally not guessed.
 */
public final class BossCatalog {
    public enum Kind { MOD_BOSS, UNIQUE_BOSS, FINAL_BOSS }

    public record Boss(String id, String name, int threat, String sourceMod,
                       String location, Kind kind, String status,
                       int health, int attackDamage, int phases) {}

    private static Boss unique(String id, String name, int threat, String location) {
        return new Boss(id, name, threat, "Worlds Beyond", location,
            id.equals("boss_100_first_architect") ? Kind.FINAL_BOSS : Kind.UNIQUE_BOSS, "DESIGN_ONLY",
            suggestedHealth(threat), suggestedDamage(threat), id.equals("boss_100_first_architect") ? 4 : (threat >= 70 && threat % 10 == 0 ? 3 : 1));
    }

    private static Boss mod(String id, String name, int threat, String source,
                            String location) {
        return new Boss(id, name, threat, source, location, Kind.MOD_BOSS,
            "REGISTRY_ID_AND_VERSION_CHECK_REQUIRED",
            suggestedHealth(threat), suggestedDamage(threat), 1);
    }

    private static final List<Boss> BOSSES = List.of(
        mod("boss_01_starlit_crusher", "Звёздный Крушитель", 1, "Blue Skies", "Заросшее лесное святилище"),
        unique("boss_02_stone_crusher", "Каменный крушитель", 2, "Горная руина"),
        unique("boss_03_spider_matriarch", "Матриарх пауков", 3, "Паучья пещера"),
        unique("boss_04_woodland_hunter", "Древесный охотник", 4, "Древняя роща"),
        unique("boss_05_mountain_wyvern", "Горный виверн", 5, "Горное гнездо"),
        unique("boss_06_swamp_king", "Король болотных тварей", 6, "Болотное логово"),
        unique("boss_07_ironhide_giant", "Железнокожий великан", 7, "Горная крепость"),
        unique("boss_08_storm_spirit", "Дух грозы", 8, "Грозовое святилище"),
        mod("boss_09_ferrous_wroughtnaut", "Феррус Воутнаут", 9, "Mowzie's Mobs", "Подземное святилище"),
        unique("boss_10_forest_guardian", "Страж Древнего Леса", 10, "Древняя лесная арена"),

        unique("boss_11_sand_scorpion", "Песчаный скорпион", 11, "Песчаное логово"),
        unique("boss_12_tomb_guardian", "Страж забытой гробницы", 12, "Древняя гробница"),
        unique("boss_13_desert_cyclops", "Пустынный циклоп", 13, "Каменный карьер"),
        unique("boss_14_sand_witch", "Песчаная ведьма", 14, "Проклятое святилище"),
        unique("boss_15_dune_devourer", "Пожиратель дюн", 15, "Песчаная впадина"),
        unique("boss_16_cursed_knight", "Проклятый рыцарь", 16, "Разрушенная крепость"),
        unique("boss_17_golden_sphinx", "Золотой сфинкс", 17, "Храм загадок"),
        mod("boss_18_desert_dragon", "Дракон пустошей", 18, "Ice and Fire", "Драконье гнездо"),
        unique("boss_19_royal_tomb_guardian", "Страж царской гробницы", 19, "Царская гробница"),
        unique("boss_20_buried_king", "Погребённый Царь", 20, "Тронный зал под пирамидой"),

        unique("boss_21_frost_wolf", "Ледяной волкожор", 21, "Снежное логово"),
        unique("boss_22_frost_troll", "Морозный тролль", 22, "Ледяная долина"),
        unique("boss_23_snow_spider_queen", "Королева снежных пауков", 23, "Ледяная пещера"),
        unique("boss_24_ice_golem", "Ледяной голем", 24, "Замёрзшее святилище"),
        mod("boss_25_yeti", "Снежный йети", 25, "Block Factory's Bosses", "Горное логово"),
        unique("boss_26_frozen_knight", "Замёрзший рыцарь", 26, "Ледяная крепость"),
        unique("boss_27_ice_cave_master", "Хозяин ледяной пещеры", 27, "Подземная ледяная арена"),
        mod("boss_28_ice_dragon", "Морозный дракон", 28, "Ice and Fire", "Ледяное гнездо"),
        mod("boss_29_frostmaw", "Фростмау", 29, "Mowzie's Mobs", "Ледяное плато"),
        unique("boss_30_ice_heart", "Ледяное Сердце", 30, "Ледяная цитадель"),

        unique("boss_31_vine_king", "Король хищных лиан", 31, "Заросший храм"),
        unique("boss_32_venom_basilisk", "Ядовитый василиск", 32, "Змеиные руины"),
        unique("boss_33_ancient_armadillo", "Древний панцирник", 33, "Тропический карьер"),
        unique("boss_34_sunken_temple_guardian", "Хранитель затонувшего храма", 34, "Подводный храм"),
        unique("boss_35_insect_queen", "Королева насекомых", 35, "Гнездо насекомых"),
        unique("boss_36_tree_demon", "Древесный демон", 36, "Древняя роща"),
        unique("boss_37_lost_city_lord", "Хозяин затерянного города", 37, "Затерянный город"),
        unique("boss_38_jungle_stone_beast", "Каменный зверь джунглей", 38, "Храмовая арена"),
        unique("boss_39_ancient_lizard", "Древний ящер", 39, "Тропическая пещера"),
        unique("boss_40_jungle_lord", "Владыка Зарослей", 40, "Затерянный храм джунглей"),

        unique("boss_41_crimson_order_knight", "Рыцарь Багрового ордена", 41, "Крепость ордена"),
        unique("boss_42_cursed_monk", "Проклятый монах", 42, "Монастырские катакомбы"),
        unique("boss_43_soul_devourer", "Пожиратель душ", 43, "Зал душ"),
        unique("boss_44_dungeon_executioner", "Палач подземелья", 44, "Пыточная крепости"),
        unique("boss_45_blood_altar_demon", "Демон кровавого алтаря", 45, "Кровавое святилище"),
        unique("boss_46_sun_cult_guardian", "Страж солнечного культа", 46, "Храм Солнца"),
        unique("boss_47_faceless_commander", "Безликий командир", 47, "Военная цитадель"),
        unique("boss_48_cursed_king", "Король проклятых", 48, "Королевские катакомбы"),
        unique("boss_49_blood_cult_avatar", "Аватар кровавого культа", 49, "Ритуальная арена"),
        unique("boss_50_cult_executioner", "Палач Культа", 50, "Крепость фракции"),

        unique("boss_51_stone_devourer", "Каменный пожиратель", 51, "Подземный разлом"),
        unique("boss_52_underground_hunter", "Подземный охотник", 52, "Тёмная пещера"),
        unique("boss_53_crystal_guardian", "Кристаллический страж", 53, "Кристальная шахта"),
        unique("boss_54_deep_spider", "Глубинный паук", 54, "Паучья бездна"),
        unique("boss_55_abandoned_mine_master", "Хозяин заброшенной шахты", 55, "Заброшенная шахта"),
        unique("boss_56_deep_golem", "Древний голем глубин", 56, "Подземное святилище"),
        unique("boss_57_abyss_devourer", "Бездна — пожиратель", 57, "Бездна"),
        mod("boss_58_leviathan", "Подземный левиафан", 58, "L_Ender's Cataclysm", "Затопленная пещера"),
        unique("boss_59_lost_city_keeper", "Хранитель исчезнувшего города", 59, "Подземный город"),
        unique("boss_60_deep_colossus", "Глубинный Колосс", 60, "Подземная бездна"),

        unique("boss_61_ash_beast", "Пепельный зверь", 61, "Пепельные пустоши"),
        unique("boss_62_volcanic_golem", "Вулканический голем", 62, "Вулканическая арена"),
        unique("boss_63_lava_insect_queen", "Королева лавовых насекомых", 63, "Лавовое гнездо"),
        unique("boss_64_storm_devourer", "Пожиратель бурь", 64, "Штормовое плато"),
        mod("boss_65_fire_dragon", "Древний огненный дракон", 65, "Ice and Fire", "Огненное гнездо"),
        unique("boss_66_molten_titan", "Титан раскалённых земель", 66, "Раскалённая арена"),
        unique("boss_67_fallen_sky_guardian", "Падший страж небес", 67, "Небесные руины"),
        unique("boss_68_volcano_lord", "Владыка вулкана", 68, "Кратер вулкана"),
        unique("boss_69_ash_phoenix", "Пепельный феникс", 69, "Пепельное святилище"),
        unique("boss_70_ash_stormcaller", "Буревестник Пепла", 70, "Пепельный континент"),

        unique("boss_71_ancient_land_hunter", "Охотник древних земель", 71, "Охотничьи угодья"),
        unique("boss_72_beast_king", "Король чудовищ", 72, "Логово чудовищ"),
        mod("boss_73_magnetron", "Магнитрон", 73, "Alex's Caves", "Магнитная пещера"),
        mod("boss_74_tremorzilla", "Треморзилла", 74, "Alex's Caves", "Доисторическая долина"),
        unique("boss_75_immortal_guardian", "Бессмертный страж", 75, "Зал бессмертия"),
        unique("boss_76_rift_leviathan", "Левиафан разлома", 76, "Пространственный разлом"),
        mod("boss_77_ancient_dragon", "Древний дракон", 77, "Ice and Fire", "Драконья цитадель"),
        unique("boss_78_fortress_breaker", "Разрушитель крепостей", 78, "Крепость испытаний"),
        unique("boss_79_dimension_master", "Хозяин измерений", 79, "Арена измерений"),
        unique("boss_80_riftbreaker", "Разломщик", 80, "Арена разлома"),

        mod("boss_81_ignis", "Усиленный Игнис", 81, "L_Ender's Cataclysm", "Огненная арена"),
        mod("boss_82_ancient_remnant", "Древний Ремнант", 82, "L_Ender's Cataclysm", "Древний храм"),
        mod("boss_83_tremorzilla", "Треморзилла", 83, "Alex's Caves", "Искажённая долина"),
        mod("boss_84_immortal", "Бессмертный", 84, "EEEAB's Mobs", "Зал бессмертных"),
        mod("boss_85_maledictus", "Мальедиктус", 85, "L_Ender's Cataclysm", "Проклятая арена"),
        mod("boss_86_ice_dragon", "Король ледяных драконов", 86, "Ice and Fire", "Ледяная цитадель"),
        unique("boss_87_world_keeper", "Хранитель миров", 87, "Стихийное святилище"),
        unique("boss_88_sky_destroyer", "Разрушитель небес", 88, "Парящая крепость"),
        unique("boss_89_abyss_archdemon", "Архидемон бездны", 89, "Бездна"),
        unique("boss_90_archon", "Архонт испытаний", 90, "Забытый храм испытаний"),

        unique("boss_91_seven_worlds_judge", "Судья семи миров", 91, "Зал семи испытаний"),
        unique("boss_92_eternity_dragon", "Дракон вечности", 92, "Небесное гнездо"),
        unique("boss_93_time_devourer", "Пожиратель времени", 93, "Часовая цитадель"),
        unique("boss_94_first_fallen_god", "Первый падший бог", 94, "Падшее святилище"),
        unique("boss_95_destruction_titan", "Титан разрушения", 95, "Разрушенный мир"),
        unique("boss_96_void_king", "Король пустоты", 96, "Пустотная арена"),
        unique("boss_97_last_guardian", "Последний страж", 97, "Последний бастион"),
        unique("boss_98_ancient_architect", "Древний архитектор", 98, "Зал архитекторов"),
        unique("boss_99_end_herald", "Предвестник конца", 99, "Предфинальная арена"),
        unique("boss_100_first_architect", "Первый Архитектор", 100, "Святилище Первого Архитектора")
    );

    private record Index(Map<String, Boss> byId) {}
    private static final Index INDEX = buildIndex();

    private static Index buildIndex() {
        Map<String, Boss> byId = new HashMap<>();
        for (Boss boss : BOSSES) {
            if (boss.threat() < 1 || boss.threat() > 100) {
                throw new IllegalStateException("Boss threat rating is outside the catalogue: " + boss.id());
            }
            if (byId.putIfAbsent(boss.id(), boss) != null) {
                throw new IllegalStateException("Duplicate boss ID: " + boss.id());
            }
        }
        return new Index(Map.copyOf(byId));
    }

    private static int suggestedHealth(int threat) {
        if (threat >= 100) return 30000;
        if (threat % 10 == 0) return 2200 + (threat / 10 - 1) * 650;
        return 160 + threat * 38;
    }

    private static int suggestedDamage(int threat) {
        if (threat >= 100) return 55;
        if (threat % 10 == 0) return 16 + (threat / 10) * 4;
        return 5 + threat / 2;
    }

    private BossCatalog() {}

    public static List<Boss> all() {
        return BOSSES;
    }

    public static Boss byId(String id) {
        return id == null ? null : INDEX.byId().get(id);
    }

    public static String describe() {
        StringBuilder text = new StringBuilder("Боссы Worlds Beyond для исследования открытого мира (число в скобках — оценка опасности, не этаж):");
        for (Boss boss : BOSSES) {
            text.append("\n").append(boss.name()).append(" [опасность ").append(boss.threat()).append("] — ")
                .append(boss.location()).append(" [").append(boss.sourceMod()).append("; ")
                .append(boss.status()).append("]");
        }
        return text.toString();
    }
}
