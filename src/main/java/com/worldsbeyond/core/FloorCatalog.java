package com.worldsbeyond.core;

import java.util.List;

/**
 * The campaign's approved floor-to-mod plan.
 * This is planning metadata: it does not yet spawn bosses or prove that every
 * listed entity exists in the user's exact mod versions.
 */
public final class FloorCatalog {
    public record Zone(int firstFloor, int lastFloor, String title,
                       String terrain, List<String> bossMods,
                       String bossPlan, boolean eternalWinter) {
        public boolean contains(int floor) {
            return floor >= firstFloor && floor <= lastFloor;
        }

        public boolean isMilestoneFloor(int floor) {
            return floor >= 10 && floor <= 100 && floor % 10 == 0;
        }
    }

    private static final List<Zone> ZONES = List.of(
        new Zone(1, 10, "Забытые земли и древние леса",
            "Единая природная тема на всех десяти этажах: древние леса, заросшие руины, холмы, реки, долины, скалистые горы и пещеры; процедурное размещение биомов и локаций, обычная смена погоды без вечной зимы",
            List.of("Mowzie's Mobs", "Eternal Tales", "Dungeons and Combat"),
            "Боссы и мини-боссы из выбранных модов, соответствующие древним лесам, руинам, горам и пещерам", false),
        new Zone(11, 20, "Пустыни и древние руины",
            "Пустыни, каньоны и руины",
            List.of("Ice and Fire", "L_Ender's Cataclysm", "Eternal Tales"),
            "Драконы, стражи руин и боссы пустынных арен", false),
        new Zone(21, 30, "Ледяные земли",
            "Снежные горы, ледяные пещеры и вечная зима",
            List.of("Alex's Caves", "Mowzie's Mobs", "EEEAB's Mobs"),
            "Ледяные и подземные боссы; постоянная зимняя погода", true),
        new Zone(31, 40, "Тропические острова",
            "Джунгли, острова и влажные пещеры",
            List.of("Dungeons and Combat", "Block Factory's Bosses", "L_Ender's Cataclysm"),
            "Боссы фракций, островных арен и скрытых подземелий", false),
        new Zone(41, 50, "Подземелья и территории фракций",
            "Крепости, катакомбы, культистские владения и территории фракций Dungeons and Combat",
            List.of("Dungeons and Combat", "Eternal Tales", "Ice and Fire"),
            "Боссы фракций, культистские командиры и охранники подземелий", false),
        new Zone(51, 60, "Подземные владения",
            "Подземелья и территории других модов",
            List.of("L_Ender's Cataclysm", "EEEAB's Mobs", "Mowzie's Mobs"),
            "Боссы глубоких подземелий и охранники сокровищ", false),
        new Zone(61, 70, "Опасные континенты",
            "Самые суровые континенты SRTG",
            List.of("Block Factory's Bosses", "Eternal Tales", "Ice and Fire"),
            "Сильные боссы открытых континентов и древних логовищ", false),
        new Zone(71, 80, "Земли чудовищ",
            "Случайные тематические территории боссов из подключённых модов, логова и охотничьи арены",
            List.of("Alex's Caves", "L_Ender's Cataclysm", "Dungeons and Combat"),
            "Боссы арен, катакомб и опасных территорий", false),
        new Zone(81, 90, "Искажённые миры",
            "Пространственные разломы, нестабильные биомы, парящие острова и усиленные арены",
            List.of("Все поддерживаемые моды"),
            "Усиленные версии сильнейших боссов разных модов", false),
        new Zone(91, 99, "Легендарные земли",
            "Древние святилища, случайно расположенные испытательные комплексы и легендарные арены",
            List.of("Все поддерживаемые моды"),
            "Самые сильные боссы всех модов и особые испытания", false),
        new Zone(100, 100, "Последний этаж",
            "Финальная арена Worlds Beyond",
            List.of("Worlds Beyond"),
            "Финальный уникальный босс Worlds Beyond", false)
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
        int nextMilestone = Math.min(100, ((floor / 10) + 1) * 10);
        String milestone = zone.isMilestoneFloor(floor)
            ? " Это рубежный этаж с обязательным боссом."
            : " Следующий боссовой рубеж: этаж " + nextMilestone + ".";
        return "Зона: " + zone.title()
            + " (" + zone.firstFloor() + "–" + zone.lastFloor() + "). "
            + "Местность: " + zone.terrain() + ". "
            + "Моды: " + String.join(", ", zone.bossMods()) + ". "
            + "План боссов: " + zone.bossPlan() + "."
            + (zone.eternalWinter() ? " Здесь действует вечная зима." : "")
            + milestone;
    }
}
