package com.worldsbeyond.core;

import java.util.List;

/**
 * Central catalogue for the 100-floor campaign.
 * Boss names are candidate rosters; entity registry IDs are verified separately
 * against the exact mod jars before automatic spawning is enabled.
 */
public final class FloorCatalog {
    public record Zone(int firstFloor, int lastFloor, String title,
                       String terrain, String bossMod, String bossRoster,
                       boolean eternalWinter) {
        public boolean contains(int floor) {
            return floor >= firstFloor && floor <= lastFloor;
        }

        public boolean isMilestoneFloor(int floor) {
            return floor == lastFloor;
        }
    }

    private static final List<Zone> ZONES = List.of(
        new Zone(1, 10, "Лесные и горные территории", "Леса, холмы и горные массивы SRTG",
            "Mowzie's Mobs", "Ferrous Wroughtnaut, Frostmaw, Umvuthi, Tongbi", false),
        new Zone(11, 20, "Пустыни и древние руины", "Пустыни, каньоны и руины",
            "Eternal Tales", "Unahzaal, Grotesterk / Stormtiger, Ice Dragon, Ekatebrina, Rock-Blaze, Nyetet / Fallen Titan", false),
        new Zone(21, 30, "Ледяные земли", "Снежные горы, ледяные пещеры и вечная зима",
            "Alex's Caves", "Tremorzilla, Luxtructosaurus, Forsaken, Magnetron", true),
        new Zone(31, 40, "Тропические острова", "Джунгли, острова и влажные пещеры",
            "EEEAB's Mobs", "Corpse Warlock, Realmwarden, Relic Annihilator, The Immortal", false),
        new Zone(41, 50, "Земли фракций", "Территории и крепости Dungeons and Combat",
            "Block Factory's Bosses", "Underworld Knight, Yeti, Infernal Dragon, Sandworm", false),
        new Zone(51, 60, "Подземные владения", "Подземелья и территории других модов",
            "L_Ender's Cataclysm", "Netherite Monstrosity, Ender Guardian, Harbinger, Ancient Remnant", false),
        new Zone(61, 70, "Опасные континенты", "Самые суровые континенты SRTG",
            "Eternal Tales", "Unahzaal, Grotesterk / Stormtiger, Ice Dragon, Ekatebrina, Rock-Blaze, Nyetet / Fallen Titan", false),
        new Zone(71, 80, "Царства катаклизмов", "Арены и владения боссов Cataclysm",
            "L_Ender's Cataclysm", "Ignis, Leviathan, Scylla, Maledictus", false),
        new Zone(81, 90, "Предел силы", "Усиленные арены и смешанные биомы",
            "Разные моды", "Сильнейшие боссы Mowzie's Mobs, Eternal Tales, Alex's Caves, EEEAB's Mobs и Cataclysm", false),
        new Zone(91, 99, "Легендарные испытания", "Испытательные арены и уникальные измерения",
            "Worlds Beyond", "Уникальные усиленные противники", false),
        new Zone(100, 100, "Последний этаж", "Финальная арена Worlds Beyond",
            "Worlds Beyond / Eternal Tales", "Unahzaal или собственный финальный босс", false)
    );

    private FloorCatalog() {}

    public static Zone getZone(int floor) {
        int safeFloor = Math.max(1, Math.min(100, floor));
        return ZONES.stream()
            .filter(zone -> zone.contains(safeFloor))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No zone for floor " + safeFloor));
    }

    public static String describe(int floor) {
        Zone zone = getZone(floor);
        String milestone = zone.isMilestoneFloor(floor)
            ? " Да — это боссовой этаж зоны."
            : " Следующий боссовой этаж зоны: " + zone.lastFloor() + ".";
        return "Зона: " + zone.title()
            + " (" + zone.firstFloor() + "–" + zone.lastFloor() + "). "
            + "Местность: " + zone.terrain() + ". "
            + "Боссы: " + zone.bossMod() + " — " + zone.bossRoster() + "."
            + (zone.eternalWinter() ? " Здесь действует вечная зима." : "")
            + milestone;
    }
}
