package com.worldsbeyond.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/** Optional Hazen 'N Stuff rewards for the 65 canonical Divine Path patrons. */
public final class DivineEquipmentCatalog {
    public enum RewardType { WEAPON, ARMOR }

    public enum EffectType {
        POWER("Усиление атаки"), GUARD("Защитная стойкость"),
        SWIFTNESS("Божественная скорость"), REGENERATION("Восстановление"),
        FIRE_WARD("Защита от огня"), WATER_BREATH("Дыхание глубин"),
        NIGHT_SIGHT("Зрение во тьме"), LEAP("Лёгкость прыжка"),
        FORTUNE("Божественная удача"), HASTE("Ускорение"),
        ABSORPTION("Поглощение урона"), FEATHERFALL("Лёгкость падения");

        private final String displayName;
        EffectType(String displayName) { this.displayName = displayName; }
        public String displayName() { return displayName; }
    }

    public record Reward(String deityId, RewardType type, String rewardId,
            String displayName, List<String> itemIds, EffectType primaryEffect,
            EffectType secondaryEffect, String effectDescription) {
        public boolean isArmorSet() { return type == RewardType.ARMOR; }
    }

    private static final List<EffectType> EFFECTS = List.of(EffectType.values());
    private static final Map<String, Reward> REWARDS = create();

    private DivineEquipmentCatalog() {}

    private static Map<String, Reward> create() {
        // Registry paths checked against the Hazen_N_Stuff Forge 1.20.1 source branch.
        // ARMOR rows resolve to a complete helmet/chestplate/leggings/boots set.
        String[][] assignments = {
            {"zeus","WEAPON","ionic_splitter"},
            {"athena","ARMOR","atlas"},
            {"ares","ARMOR","flesh_mass"},
            {"poseidon","WEAPON","ice_pike"},
            {"apollo","ARMOR","seraph"},
            {"hephaestus","ARMOR","pyrium"},
            {"hermes","WEAPON","fireblossom_rapier"},
            {"hades","ARMOR","ender_dragon"},
            {"hecate","WEAPON","insania_aeternus"},
            {"odin","ARMOR","mithril_battlemage"},
            {"thor","ARMOR","thunder_prowler"},
            {"freya","ARMOR","fireblossom_battlemage"},
            {"tyr","ARMOR","legionnaire_commander"},
            {"heimdall","WEAPON","excalibur"},
            {"loki","WEAPON","umbranova"},
            {"baldr","WEAPON","divine_scepter"},
            {"hel","ARMOR","cryogenic_ruler"},
            {"ra","ARMOR","blazeborne"},
            {"anubis","WEAPON","ravens_bane"},
            {"isis","WEAPON","o_fortuna"},
            {"set","ARMOR","hazel"},
            {"horus","WEAPON","excalibur"},
            {"thoth","ARMOR","alchemist_supreme"},
            {"hathor","WEAPON","blossom_of_the_enchantress"},
            {"sobek","WEAPON","legionnaire_warlock_axe"},
            {"amaterasu","WEAPON","excalibur"},
            {"susanoo","WEAPON","draconic_splitter"},
            {"tsukuyomi","WEAPON","umbranova"},
            {"izanagi","WEAPON","divine_scepter"},
            {"izanami","WEAPON","the_devourer"},
            {"inari","WEAPON","o_fortuna"},
            {"raijin","WEAPON","ionic_splitter"},
            {"fuujin","WEAPON","fireblossom_rapier"},
            {"perun","WEAPON","ionic_splitter"},
            {"veles","WEAPON","grimoire_staff"},
            {"mokosh","WEAPON","o_fortuna"},
            {"svarog","WEAPON","draconic_splitter"},
            {"dazhbog","WEAPON","divine_scepter"},
            {"stribog","WEAPON","fireblossom_rapier"},
            {"mara","WEAPON","ravens_bane"},
            {"yarilo","WEAPON","devastator"},
            {"dagda","WEAPON","o_fortuna"},
            {"morrigan","WEAPON","devastator"},
            {"lugh","WEAPON","excalibur"},
            {"cernunnos","ARMOR","creaking_sorcerer"},
            {"jade_emperor","ARMOR","legionnaire_ruler"},
            {"nezha","WEAPON","legionnaire_warlock_axe"},
            {"dragon_king","WEAPON","ice_pike"},
            {"sun_wukong","WEAPON","o_fortuna"},
            {"shiva","ARMOR","pyrium_battlemage"},
            {"vishnu","WEAPON","divine_scepter"},
            {"durga","WEAPON","devastator"},
            {"ganesha","WEAPON","provocation"},
            {"quetzalcoatl","WEAPON","fireblossom_rapier"},
            {"huitzilopochtli","WEAPON","draconic_splitter"},
            {"tezcatlipoca","ARMOR","infestation"},
            {"tlaloc","WEAPON","ice_pike"},
            {"marduk","WEAPON","the_devourer"},
            {"ishtar","WEAPON","excalibur"},
            {"enki","WEAPON","grimoire_staff"},
            {"shamash","WEAPON","divine_scepter"},
            {"maui","WEAPON","legionnaire_warlock_axe"},
            {"pele","WEAPON","draconic_splitter"},
            {"tangaroa","WEAPON","ice_pike"},
            {"tane","WEAPON","blossom_of_the_enchantress"}
        };

        Map<String, Reward> result = new LinkedHashMap<>();
        Map<String, EffectType[]> effectPairs = assignEffectPairs(DivineCatalog.all());
        for (int index = 0; index < assignments.length; index++) {
            String[] row = assignments[index];
            String deityId = row[0];
            RewardType type = RewardType.valueOf(row[1]);
            String assetId = row[2];
            DivineCatalog.Deity deity = DivineCatalog.byId(deityId);
            if (deity == null) throw new IllegalStateException("Unknown deity: " + deityId);

            List<String> itemIds;
            String rewardId;
            String displayName;
            if (type == RewardType.ARMOR) {
                itemIds = List.of(assetId + "_helmet", assetId + "_chestplate",
                    assetId + "_leggings", assetId + "_boots");
                rewardId = "armor:" + assetId;
                displayName = armorName(assetId);
            } else {
                itemIds = List.of(assetId);
                rewardId = "weapon:" + assetId;
                displayName = weaponName(assetId);
            }

            // Prefer effects that fit the patron's specialization, while keeping all 65
            // unordered pairs unique across the full pantheon catalogue.
            EffectType[] pair = effectPairs.get(deityId);
            if (pair == null) throw new IllegalStateException("Missing focus-aligned effect pair: " + deityId);
            EffectType first = pair[0];
            EffectType second = pair[1];
            String description = deity.blessingSummary() + ". Даёт "
                + first.displayName() + " и " + second.displayName() + ".";

            Reward reward = new Reward(deityId, type, rewardId,
                displayName + " • " + deity.name(), itemIds, first, second, description);
            if (result.putIfAbsent(deityId, reward) != null) {
                throw new IllegalStateException("Duplicate reward: " + deityId);
            }
        }

        if (result.size() != DivineCatalog.all().size()) {
            throw new IllegalStateException("Hazen reward catalogue must cover all deities.");
        }
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            if (!result.containsKey(deity.id())) {
                throw new IllegalStateException("Missing Hazen reward: " + deity.id());
            }
        }
        return Map.copyOf(result);
    }

    private static Map<String, EffectType[]> assignEffectPairs(List<DivineCatalog.Deity> deities) {
        Map<String, EffectType[]> assigned = new LinkedHashMap<>();
        Map<String, DivineCatalog.Deity> owners = new LinkedHashMap<>();
        for (DivineCatalog.Deity deity : deities) {
            if (!assignEffectPair(deity, assigned, owners, new HashSet<>())) {
                throw new IllegalStateException("Could not assign a unique focus-aligned blessing to " + deity.id());
            }
        }
        return assigned;
    }

    /** Bipartite matching prevents early entries from exhausting a later patron's themed pairs. */
    private static boolean assignEffectPair(DivineCatalog.Deity deity,
            Map<String, EffectType[]> assigned, Map<String, DivineCatalog.Deity> owners,
            Set<String> visitedPairs) {
        List<EffectType> preferred = preferredEffects(deity.focus());
        List<EffectType[]> candidates = new java.util.ArrayList<>();
        for (int first = 0; first < EFFECTS.size() - 1; first++) {
            for (int second = first + 1; second < EFFECTS.size(); second++) {
                EffectType a = EFFECTS.get(first);
                EffectType b = EFFECTS.get(second);
                if (preferred.contains(a) || preferred.contains(b)) {
                    candidates.add(new EffectType[] { a, b });
                }
            }
        }
        int start = Math.floorMod(deity.id().hashCode(), candidates.size());
        candidates.sort((left, right) -> {
            int leftRank = Math.min(rank(preferred, left[0]), rank(preferred, left[1]));
            int rightRank = Math.min(rank(preferred, right[0]), rank(preferred, right[1]));
            return Integer.compare(leftRank, rightRank);
        });
        // Rotate equal-priority options deterministically by deity ID.
        java.util.Collections.rotate(candidates, -start);
        for (EffectType[] pair : candidates) {
            String key = pairKey(pair[0], pair[1]);
            if (!visitedPairs.add(key)) continue;
            DivineCatalog.Deity previous = owners.get(key);
            if (previous == null || assignEffectPair(previous, assigned, owners, visitedPairs)) {
                owners.put(key, deity);
                assigned.put(deity.id(), orderedPair(preferred, pair));
                return true;
            }
        }
        return false;
    }

    private static int rank(List<EffectType> preferred, EffectType effect) {
        int rank = preferred.indexOf(effect);
        return rank < 0 ? 100 : rank;
    }

    private static EffectType[] orderedPair(List<EffectType> preferred, EffectType[] pair) {
        int firstRank = rank(preferred, pair[0]);
        int secondRank = rank(preferred, pair[1]);
        return secondRank < firstRank
            ? new EffectType[] { pair[1], pair[0] } : pair.clone();
    }

    private static String pairKey(EffectType first, EffectType second) {
        return first.ordinal() < second.ordinal()
            ? first.name() + "/" + second.name() : second.name() + "/" + first.name();
    }

    private static List<EffectType> preferredEffects(DivineCatalog.Focus focus) {
        return switch (focus) {
            case COMBAT -> List.of(EffectType.POWER, EffectType.HASTE, EffectType.SWIFTNESS);
            case DEFENSE -> List.of(EffectType.GUARD, EffectType.ABSORPTION, EffectType.FEATHERFALL);
            case MAGIC -> List.of(EffectType.NIGHT_SIGHT, EffectType.HASTE, EffectType.FORTUNE);
            case RECOVERY -> List.of(EffectType.REGENERATION, EffectType.ABSORPTION, EffectType.WATER_BREATH);
            case EXPLORATION -> List.of(EffectType.SWIFTNESS, EffectType.NIGHT_SIGHT, EffectType.LEAP);
            case ELEMENTAL -> List.of(EffectType.FIRE_WARD, EffectType.WATER_BREATH, EffectType.POWER);
            case BALANCED -> List.of(EffectType.ABSORPTION, EffectType.FORTUNE, EffectType.SWIFTNESS);
        };
    }

    private static String armorName(String id) {
        return switch (id) {
            case "hazel" -> "Доспехи Хейзел";
            case "blazeborne" -> "Доспехи Пламеннорождённого";
            case "cryogenic_ruler" -> "Доспехи Криогенного владыки";
            case "creaking_sorcerer" -> "Доспехи Скрипучего чародея";
            case "thunder_prowler" -> "Доспехи Грозового охотника";
            case "ender_dragon" -> "Доспехи Дракона Края";
            case "flesh_mass" -> "Доспехи Плоти";
            case "alchemist_supreme" -> "Доспехи Верховного алхимика";
            case "seraph" -> "Доспехи Серафима";
            case "infestation" -> "Доспехи Заражения";
            case "pyrium" -> "Пириумные доспехи";
            case "pyrium_battlemage" -> "Пириумные доспехи боевого мага";
            case "legionnaire_ruler" -> "Доспехи Правителя легиона";
            case "legionnaire_commander" -> "Доспехи Командира легиона";
            case "mithril_battlemage" -> "Мифриловые доспехи боевого мага";
            case "fireblossom_battlemage" -> "Доспехи Боевого мага огнецвета";
            case "atlas" -> "Доспехи Атласа";
            default -> id;
        };
    }

    private static String weaponName(String id) {
        return switch (id) {
            case "fireblossom_rapier" -> "Рапира Огнецвета";
            case "draconic_splitter" -> "Драконий рассекатель";
            case "ravens_bane" -> "Погибель ворона";
            case "ice_pike" -> "Ледяная пика";
            case "o_fortuna" -> "О Фортуна";
            case "ionic_splitter" -> "Ионный рассекатель";
            case "umbranova" -> "Умбранова";
            case "devastator" -> "Опустошитель";
            case "provocation" -> "Провокация";
            case "excalibur" -> "Экскалибур";
            case "the_devourer" -> "Пожиратель";
            case "legionnaire_warlock_axe" -> "Боевой топор легионера-колдуна";
            case "enderconic_scepter" -> "Эндерконический скипетр";
            case "divine_scepter" -> "Божественный скипетр";
            case "grimoire_staff" -> "Посох гримуара";
            case "insania_aeternus" -> "Инсания Этернус";
            case "blossom_of_the_enchantress" -> "Цветок чародейки";
            default -> id;
        };
    }

    public static Reward byDeityId(String deityId) { return REWARDS.get(deityId); }
    public static List<Reward> all() { return List.copyOf(REWARDS.values()); }
    public static long count(RewardType type) {
        return REWARDS.values().stream().filter(reward -> reward.type() == type).count();
    }
}
