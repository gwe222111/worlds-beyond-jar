package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Random;

/** Rare patron contracts. All state changes must be invoked by server-side handlers. */
public final class DivineQuestSystem {
    private static final String ROOT = "WorldsBeyondDivineQuest";
    private static final String OFFER = "Offer";
    private static final String ACTIVE = "Active";
    private static final String LAST_OFFER_DAY = "LastOfferDay";

    public record Contract(String id, String title, String objective, QuestCatalog.Rank rank,
                           int minFloor, int favorReward) {}

    private static final List<Contract> CONTRACTS = List.of(
        new Contract("patron_hunt", "Воля покровителя", "Победить сильных противников", QuestCatalog.Rank.C, 1, 50),
        new Contract("patron_explore", "След божества", "Открыть неизвестную область этажа", QuestCatalog.Rank.B, 11, 75),
        new Contract("patron_trial", "Испытание избранного", "Победить мини-босса", QuestCatalog.Rank.A, 21, 100),
        new Contract("patron_boss", "Подвиг во имя покровителя", "Победить босса этажа", QuestCatalog.Rank.S, 41, 150)
    );

    private DivineQuestSystem() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, CompoundTag.TAG_COMPOUND)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }

    public static Contract getOffer(ServerPlayer player) {
        return find(data(player).getString(OFFER));
    }

    public static Contract getActive(ServerPlayer player) {
        return find(data(player).getString(ACTIVE));
    }

    /**
     * Called at most once per in-game day by a server tick hook.
     * A 1-in-12 chance makes patron offers uncommon; an existing offer/contract
     * prevents another one from being generated.
     */
    public static Contract tryCreateDailyOffer(ServerPlayer player, long dayTime, Random random) {
        if (!DivineProgress.hasPatron(player)) return null;
        CompoundTag tag = data(player);
        long day = Math.floorDiv(dayTime, 24000L);
        if (tag.getLong(LAST_OFFER_DAY) == day) return null;
        tag.putLong(LAST_OFFER_DAY, day);
        if (!tag.getString(OFFER).isBlank() || !tag.getString(ACTIVE).isBlank()) return null;
        if (random.nextInt(12) != 0) return null;
        int floor = FloorProgress.get(player);
        List<Contract> available = CONTRACTS.stream().filter(q -> q.minFloor() <= floor).toList();
        if (available.isEmpty()) return null;
        Contract selected = available.get(random.nextInt(available.size()));
        tag.putString(OFFER, selected.id());
        return selected;
    }

    public static boolean acceptOffer(ServerPlayer player) {
        CompoundTag tag = data(player);
        String offer = tag.getString(OFFER);
        if (offer.isBlank() || find(offer) == null || !tag.getString(ACTIVE).isBlank()) return false;
        tag.putString(ACTIVE, offer);
        tag.putString(OFFER, "");
        return true;
    }

    /** Called only after the server verifies the active contract's objective. */
    public static boolean completeActive(ServerPlayer player) {
        CompoundTag tag = data(player);
        Contract contract = find(tag.getString(ACTIVE));
        if (contract == null) return false;
        tag.putString(ACTIVE, "");
        DivineProgress.addFavor(player, contract.favorReward());
        DivineProgress.addTrainingXP(player, Math.max(100, contract.favorReward() * 4));
        PlayerQuestProgress.rewardDivineQuest(player);
        WorldsBeyondNetwork.syncDivineSkillTree(player);
        return true;
    }

    /** Called by server-side expiry/failure logic. */
    public static boolean failActive(ServerPlayer player) {
        CompoundTag tag = data(player);
        if (find(tag.getString(ACTIVE)) == null) return false;
        tag.putString(ACTIVE, "");
        PlayerQuestProgress.penalizeDivineQuest(player);
        return true;
    }

    private static Contract find(String id) {
        return CONTRACTS.stream().filter(q -> q.id().equals(id)).findFirst().orElse(null);
    }
}
