package com.worldsbeyond.core;

import java.util.List;

/** Campaign themes and procedural terrain guidance for all 100 floors. */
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
            "Процедурные лесные биомы, холмы, реки, долины, скалистые возвышенности, пещеры и заросшие руины; обычная смена погоды без вечной зимы",
            List.of("Mowzie's Mobs", "Eternal Tales", "Dungeons and Combat"),
            "Боссы и мини-боссы древних лесов, руин, гор и пещер", false),
        new Zone(11, 20, "Погребённые царства",
            "Пустыни, красные каньоны, плато, подземные гробницы и погребённые города",
            List.of("Eternal Tales", "L_Ender's Cataclysm", "Ice and Fire"),
            "Стражи руин, пустынные чудовища и боссы древних царств", false),
        new Zone(21, 30, "Ледяные глубины",
            "Ледяные пики, снежные склоны, замёрзшие пещеры и глубокие ущелья; без принудительной вечной зимы",
            List.of("Alex's Caves", "Mowzie's Mobs", "EEEAB's Mobs"),
            "Ледяные и подземные боссы", false),
        new Zone(31, 40, "Затерянные джунгли",
            "Тропические джунгли, бамбуковые рощи, влажные низины и скрытые пещеры",
            List.of("Dungeons and Combat", "Block Factory's Bosses", "L_Ender's Cataclysm"),
            "Боссы фракций, островных арен и скрытых подземелий", false),
        new Zone(41, 50, "Царство механизмов и культов",
            "Сухие плато, каменные пустоши, крепости, катакомбы и культовые комплексы",
            List.of("Dungeons and Combat", "Eternal Tales", "Ice and Fire"),
            "Боссы фракций, культистские командиры и охранники подземелий", false),
        new Zone(51, 60, "Бездна",
            "Глубокие пещеры, карстовые провалы, подземные озёра и древние подземные владения",
            List.of("L_Ender's Cataclysm", "EEEAB's Mobs", "Mowzie's Mobs"),
            "Боссы глубоких подземелий и охранники сокровищ", false),
        new Zone(61, 70, "Пепельные пустоши",
            "Выжженные саванны, эродированные каньоны, каменные пустыни и вулканические области",
            List.of("Block Factory's Bosses", "Eternal Tales", "Ice and Fire"),
            "Сильные боссы открытых пустошей и древних логовищ", false),
        new Zone(71, 80, "Искажённое измерение",
            "Мрачные леса, древние хвойные чащи, горные луга и аномальные области",
            List.of("Alex's Caves", "L_Ender's Cataclysm", "Dungeons and Combat"),
            "Боссы арен, катакомб и опасных территорий", false),
        new Zone(81, 90, "Небесные владения",
            "Высокогорные пики, каменные шпили, цветущие высоты и усиленный рельеф",
            List.of("Все поддерживаемые моды"),
            "Усиленные версии сильнейших боссов разных модов", false),
        new Zone(91, 99, "Конец миров",
            "Острова Края, парящие архипелаги, разломы и легендарные арены",
            List.of("Все поддерживаемые моды"),
            "Самые сильные боссы всех модов и особые испытания", false),
        new Zone(100, 100, "Последний этаж",
            "Финальная изменённая территория и арена Первого Архитектора",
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
            + milestone;
    }
}
