package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Rare patron contracts. All state changes are server-authoritative and saved per player. */
public final class DivineQuestSystem {
    private static final String ROOT = "WorldsBeyondDivineQuest";
    private static final String OFFER = "Offer";
    private static final String ACTIVE = "Active";
    private static final String PROGRESS = "Progress";
    private static final String LAST_OFFER_DAY = "LastOfferDay";
    private static final String HAS_OFFER_DAY = "HasOfferDay";
    private static final String ACCEPTED_DAY = "AcceptedDay";
    private static final String HAS_ACCEPTED_DAY = "HasAcceptedDay";
    public static final long CONTRACT_DURATION_DAYS = 3L;

    public record Contract(String id, String title, String objective, QuestCatalog.Rank rank,
                           int minFloor, int favorReward, int requiredProgress) {}

    private static final List<Contract> CONTRACTS = List.of(
        new Contract("patron_hunt", "Воля покровителя",
            "Победить пять сильных противников", QuestCatalog.Rank.C, 1, 50, 5),
        new Contract("patron_explore", "След божества",
            "Открыть неизвестную область этажа", QuestCatalog.Rank.B, 11, 75, 1),
        new Contract("patron_trial", "Испытание избранного",
            "Победить мини-босса", QuestCatalog.Rank.A, 21, 100, 1),
        new Contract("patron_boss", "Подвиг во имя покровителя",
            "Победить босса этажа", QuestCatalog.Rank.S, 41, 150, 1)
    );

    private DivineQuestSystem() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, CompoundTag.TAG_COMPOUND)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }

    public static List<Contract> allContracts() {
        return CONTRACTS;
    }

    public static Contract getOffer(ServerPlayer player) {
        return find(data(player).getString(OFFER));
    }

    public static Contract getActive(ServerPlayer player) {
        return find(data(player).getString(ACTIVE));
    }

    public static int getProgress(ServerPlayer player) {
        Contract active = getActive(player);
        if (active == null) return 0;
        return Math.max(0, Math.min(active.requiredProgress(), data(player).getInt(PROGRESS)));
    }

    /**
     * Called at most once per in-game day. The explicit initialization flag
     * allows an offer roll on day zero instead of accidentally skipping it.
     * A 1-in-12 chance keeps patron contracts uncommon.
     */
    /** Pure day-boundary guard; a fresh save must be allowed to roll on day zero. */
    public static boolean shouldRollDailyOffer(boolean initialized, long lastOfferDay, long currentDay) {
        return !initialized || lastOfferDay != currentDay;
    }

    public static Contract tryCreateDailyOffer(ServerPlayer player, long dayTime, Random random) {
        if (player == null || random == null || !DivineProgress.hasPatron(player)) return null;
        CompoundTag tag = data(player);
        long day = Math.floorDiv(dayTime, 24000L);
        if (!shouldRollDailyOffer(tag.getBoolean(HAS_OFFER_DAY),
            tag.getLong(LAST_OFFER_DAY), day)) return null;
        tag.putLong(LAST_OFFER_DAY, day);
        tag.putBoolean(HAS_OFFER_DAY, true);

        if (!tag.getString(OFFER).isBlank() || !tag.getString(ACTIVE).isBlank()) return null;
        if (random.nextInt(12) != 0) return null;

        int floor = FloorProgress.get(player);
        List<Contract> available = CONTRACTS.stream().filter(q -> q.minFloor() <= floor).toList();
        if (available.isEmpty()) return null;

        Contract selected = available.get(random.nextInt(available.size()));
        tag.putString(OFFER, selected.id());
        return selected;
    }

    /** A contract expires after three complete in-game days; clock rollback never causes expiry. */
    public static boolean hasContractExpired(long acceptedDay, long currentDay) {
        return currentDay >= acceptedDay
            && currentDay - acceptedDay >= CONTRACT_DURATION_DAYS;
    }

    /**
     * Expire an overdue contract once. Legacy active contracts without a timestamp
     * receive a fresh deadline on their first check instead of failing immediately.
     */
    public static boolean expireActiveIfNeeded(ServerPlayer player, long dayTime) {
        if (player == null || getActive(player) == null) return false;
        CompoundTag tag = data(player);
        long currentDay = Math.floorDiv(dayTime, 24000L);
        if (!tag.getBoolean(HAS_ACCEPTED_DAY)) {
            tag.putLong(ACCEPTED_DAY, currentDay);
            tag.putBoolean(HAS_ACCEPTED_DAY, true);
            return false;
        }
        long acceptedDay = tag.getLong(ACCEPTED_DAY);
        if (!hasContractExpired(acceptedDay, currentDay)) return false;
        Contract expired = getActive(player);
        if (!failActive(player)) return false;
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "Срок поручения «" + expired.title() + "» истёк. Покровитель снизил твой текущий ранг на 10%."));
        return true;
    }

    /** In-game days remaining, rounded up; zero means expired or no active contract. */
    public static int getRemainingDays(ServerPlayer player, long dayTime) {
        if (player == null || getActive(player) == null) return 0;
        CompoundTag tag = data(player);
        if (!tag.getBoolean(HAS_ACCEPTED_DAY)) return (int) CONTRACT_DURATION_DAYS;
        long currentDay = Math.floorDiv(dayTime, 24000L);
        long elapsed = Math.max(0L, currentDay - tag.getLong(ACCEPTED_DAY));
        return (int) Math.max(0L, CONTRACT_DURATION_DAYS - elapsed);
    }

    public static boolean acceptOffer(ServerPlayer player) {
        if (player == null) return false;
        CompoundTag tag = data(player);
        Contract offer = find(tag.getString(OFFER));
        if (offer == null || offer.minFloor() > FloorProgress.get(player)
            || !tag.getString(ACTIVE).isBlank()) return false;
        tag.putString(ACTIVE, offer.id());
        tag.putString(OFFER, "");
        tag.putInt(PROGRESS, 0);
        return true;
    }

    /** Advance an accepted hunt/trial/boss contract when a qualifying enemy is defeated. */
    public static boolean recordEnemyDefeat(ServerPlayer player, LivingEntity defeated) {
        if (player == null || defeated == null || !PlayerQuestProgress.isRewardEligibleMob(defeated)) {
            return false;
        }
        Contract active = getActive(player);
        if (active == null) return false;
        float health = defeated.getMaxHealth();
        boolean qualifies = switch (active.id()) {
            case "patron_hunt" -> health >= 40.0F;
            case "patron_trial" -> health >= 100.0F;
            case "patron_boss" -> health >= 200.0F;
            default -> false;
        };
        return qualifies && advance(player, active);
    }

    /** A newly discovered atlas marker fulfils the exploration contract. */
    public static boolean recordExploration(ServerPlayer player) {
        if (player == null) return false;
        Contract active = getActive(player);
        return active != null && "patron_explore".equals(active.id()) && advance(player, active);
    }

    private static boolean advance(ServerPlayer player, Contract contract) {
        CompoundTag tag = data(player);
        int next = Math.min(contract.requiredProgress(), Math.max(0, tag.getInt(PROGRESS)) + 1);
        tag.putInt(PROGRESS, next);
        if (next >= contract.requiredProgress()) {
            if (completeActive(player)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "Поручение покровителя выполнено: " + contract.title()
                        + ". Получены благосклонность, опыт пути и +10% текущего ранга."));
                return true;
            }
            return false;
        }
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "Поручение «" + contract.title() + "»: " + next + "/" + contract.requiredProgress() + "."));
        return true;
    }

    /** Called only after the server verifies the active contract's objective. */
    public static boolean completeActive(ServerPlayer player) {
        if (player == null) return false;
        CompoundTag tag = data(player);
        Contract contract = find(tag.getString(ACTIVE));
        if (contract == null) return false;
        tag.putString(ACTIVE, "");
        tag.putInt(PROGRESS, 0);
        DivineProgress.addFavor(player, contract.favorReward());
        DivineProgress.addTrainingXP(player, Math.max(100, contract.favorReward() * 4));
        PlayerQuestProgress.rewardDivineQuest(player);
        CurrencyWallet.CoinPayout coinPayout =
            CurrencyWallet.rewardForQuestRank(player, contract.rank());
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "Награда монетами: " + coinPayout.describe() + "."));
        WorldsBeyondNetwork.syncDivineSkillTree(player);
        return true;
    }

    /** Voluntary abandonment applies the same rank penalty as a failed contract. */
    public static boolean failActive(ServerPlayer player) {
        if (player == null) return false;
        CompoundTag tag = data(player);
        if (find(tag.getString(ACTIVE)) == null) return false;
        tag.putString(ACTIVE, "");
        tag.putInt(PROGRESS, 0);
        PlayerQuestProgress.penalizeDivineQuest(player);
        return true;
    }

    private static Contract find(String id) {
        if (id == null || id.isBlank()) return null;
        return CONTRACTS.stream().filter(q -> q.id().equals(id)).findFirst().orElse(null);
    }
}
