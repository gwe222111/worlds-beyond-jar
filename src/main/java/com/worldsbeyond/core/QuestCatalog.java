package com.worldsbeyond.core;

import java.util.List;

/** Custom quest definitions; rewards are granted by server-side quest logic only. */
public final class QuestCatalog {
    public enum Rank {
        E(8, 16, 0, 0, 0, 0),
        D(16, 32, 0, 2, 0, 0),
        C(24, 48, 1, 3, 0, 0),
        B(32, 64, 2, 5, 0, 1),
        A(0, 0, 3, 8, 1, 2),
        S(0, 0, 5, 12, 2, 5);

        public final int bronzeMin, bronzeMax, silverMin, silverMax, goldMin, goldMax;

        Rank(int bronzeMin, int bronzeMax, int silverMin, int silverMax, int goldMin, int goldMax) {
            this.bronzeMin = bronzeMin;
            this.bronzeMax = bronzeMax;
            this.silverMin = silverMin;
            this.silverMax = silverMax;
            this.goldMin = goldMin;
            this.goldMax = goldMax;
        }

        public String rewardText() {
            StringBuilder result = new StringBuilder();
            if (bronzeMax > 0) result.append(bronzeMin).append("–").append(bronzeMax).append(" бронзы");
            if (silverMax > 0) {
                if (!result.isEmpty()) result.append(" + ");
                result.append(silverMin).append("–").append(silverMax).append(" серебра");
            }
            if (goldMax > 0) {
                if (!result.isEmpty()) result.append(" + ");
                result.append(goldMin).append("–").append(goldMax).append(" золота");
            }
            return result.toString();
        }
    }

    public record Quest(String id, String title, String objective, Rank rank, int minFloor) {}

    private static final List<Quest> QUESTS = List.of(
        new Quest("forest_gather", "Запасы лесника", "Собрать древесину и растения", Rank.E, 1),
        new Quest("first_hunt", "Первая охота", "Победить обычных лесных противников", Rank.E, 1),
        new Quest("ruin_scout", "Разведка руин", "Найти древние пустынные руины", Rank.D, 11),
        new Quest("canyon_clear", "Чистый каньон", "Зачистить лагерь в каньоне", Rank.C, 11),
        new Quest("frozen_cave", "Холодная вылазка", "Исследовать ледяную пещеру", Rank.C, 21),
        new Quest("ice_guardian", "Страж ледника", "Победить мини-босса ледяной зоны", Rank.B, 21),
        new Quest("jungle_relic", "Реликвия джунглей", "Найти реликвию тропического храма", Rank.B, 31),
        new Quest("faction_champion", "Чемпион фракции", "Победить чемпиона Dungeons and Combat", Rank.A, 41),
        new Quest("cataclysm_hunt", "Охота на катаклизм", "Победить босса Cataclysm", Rank.A, 51),
        new Quest("continent_trial", "Испытание континента", "Завершить испытание опасного континента", Rank.S, 61),
        new Quest("legendary_bounty", "Легендарный контракт", "Победить легендарного босса", Rank.S, 81),
        new Quest("architect_trial", "Последнее испытание", "Пройти испытание финальной арены", Rank.S, 100)
    );

    private QuestCatalog() {}

    public static List<Quest> availableAt(int floor) {
        return QUESTS.stream().filter(q -> q.minFloor() <= floor).toList();
    }

    public static Quest byId(String id) {
        return QUESTS.stream().filter(q -> q.id().equals(id)).findFirst().orElse(null);
    }

    public static String describeAt(int floor) {
        StringBuilder text = new StringBuilder("Доступные контракты для этажа ").append(floor).append(":");
        for (Quest quest : availableAt(floor)) {
            text.append("\n[").append(quest.rank()).append("] ")
                .append(quest.id()).append(" — ").append(quest.title())
                .append(": ").append(quest.objective())
                .append(". Награда: ").append(quest.rank().rewardText());
        }
        return text.toString();
    }
}
