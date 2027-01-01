package com.worldsbeyond.core;

import java.util.List;

/** World-wide quest definitions; rewards are granted by server-side quest logic only. */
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

    public record Quest(String id, String title, String objective, Rank rank) {}

    // Keep stable IDs so existing player completion records remain valid.
    private static final List<Quest> QUESTS = List.of(
        new Quest("forest_gather", "Запасы следопыта", "Собрать древесину, растения и полезные природные материалы", Rank.E),
        new Quest("first_hunt", "Первая охота", "Победить группу обычных враждебных существ", Rank.E),
        new Quest("ruin_scout", "Разведка древностей", "Найти и исследовать заброшенное сооружение", Rank.D),
        new Quest("canyon_clear", "Опасное логово", "Зачистить логово противников и осмотреть тайник", Rank.C),
        new Quest("frozen_cave", "Подземная экспедиция", "Исследовать пещеру и вернуться с редкими ресурсами", Rank.C),
        new Quest("ice_guardian", "Сильный противник", "Победить элитное существо и забрать его трофей", Rank.B),
        new Quest("jungle_relic", "Утерянная реликвия", "Найти реликвию в древнем сооружении", Rank.B),
        new Quest("faction_champion", "Чемпион ордена", "Победить командира враждебной фракции", Rank.A),
        new Quest("cataclysm_hunt", "Охота на чудовище", "Победить опасного босса из мира", Rank.A),
        new Quest("continent_trial", "Испытание исследователя", "Завершить цепочку испытаний в опасной области", Rank.S),
        new Quest("legendary_bounty", "Легендарный контракт", "Победить легендарного босса", Rank.S),
        new Quest("architect_trial", "Последнее испытание", "Пройти древнее испытание и победить его хранителя", Rank.S)
    );

    private QuestCatalog() {}

    public static Quest byId(String id) {
        return QUESTS.stream().filter(q -> q.id().equals(id)).findFirst().orElse(null);
    }

    public static String describeAll() {
        StringBuilder text = new StringBuilder("Контракты для исследования мира:");
        for (Quest quest : QUESTS) {
            text.append("\n[").append(quest.rank()).append("] ")
                .append(quest.id()).append(" — ").append(quest.title())
                .append(": ").append(quest.objective())
                .append(". Награда: ").append(quest.rank().rewardText());
        }
        return text.toString();
    }
}
