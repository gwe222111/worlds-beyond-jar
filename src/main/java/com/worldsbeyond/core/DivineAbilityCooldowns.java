package com.worldsbeyond.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Pure-data cooldown profiles for patron abilities.
 * Kept independent from MobEffects so balance rules can be tested without
 * bootstrapping Minecraft's effect registry.
 */
public final class DivineAbilityCooldowns {
    private static final Map<String, Integer> TICKS = create();

    private DivineAbilityCooldowns() {}

    private static Map<String, Integer> create() {
        Map<String, Integer> profiles = new LinkedHashMap<>();
        add(profiles, 900,
            "hermes", "loki", "horus", "tsukuyomi", "fuujin",
            "stribog", "nezha", "sun_wukong", "quetzalcoatl");
        add(profiles, 1050,
            "odin", "hecate", "heimdall", "thoth", "inari",
            "veles", "cernunnos", "enki", "shamash");
        add(profiles, 1350,
            "zeus", "ares", "poseidon", "hephaestus", "hades", "thor", "hel",
            "ra", "set", "susanoo", "izanami", "raijin", "perun", "svarog", "mara",
            "yarilo", "morrigan", "lugh", "dragon_king", "shiva", "durga",
            "huitzilopochtli", "tezcatlipoca", "marduk", "ishtar", "maui", "pele");
        add(profiles, 1500,
            "athena", "apollo", "amaterasu", "freya", "tyr", "baldr", "anubis", "isis",
            "hathor", "sobek", "izanagi", "mokosh", "dazhbog", "dagda",
            "jade_emperor", "vishnu", "ganesha", "tlaloc", "tangaroa", "tane");
        if (profiles.size() != 65) {
            throw new IllegalStateException("Expected 65 patron cooldown profiles, found " + profiles.size());
        }
        return Map.copyOf(profiles);
    }

    private static void add(Map<String, Integer> target, int ticks, String... ids) {
        if (ticks < 200) throw new IllegalArgumentException("Patron cooldown cannot be shorter than 10 seconds");
        for (String id : ids) {
            if (target.putIfAbsent(id, ticks) != null) {
                throw new IllegalStateException("Duplicate patron cooldown profile: " + id);
            }
        }
    }

    public static int ticksFor(String deityId) {
        return TICKS.getOrDefault(deityId, 1200);
    }

    /**
     * Scales the base recovery time with relic tier, ability mastery, Energy,
     * Celestial Reserve and Divine-branch passives. A reciprocal curve preserves
     * each ability's role-based base cooldown instead of flattening all endgame
     * abilities to the same minimum.
     */
    public static int scaledCooldownTicks(int baseTicks, int artifactTier, int skillRank,
                                          int energy, boolean celestialReserve, int divinePassiveRanks) {
        int base = Math.max(300, baseTicks);
        int tier = Math.max(0, artifactTier);
        int mastery = Math.max(0, skillRank);
        double masteryFactor = 1.0D / (1.0D + tier * 0.045D + mastery * 0.025D);
        int cooldown = (int) Math.ceil(base * masteryFactor);
        cooldown = DivineProgress.applyEnergyCooldownReduction(cooldown, energy);
        cooldown = DivineProgress.applyCelestialCooldownReduction(cooldown, celestialReserve);
        int passiveReduction = Math.min(15, Math.max(0, divinePassiveRanks));
        cooldown = (int) Math.ceil(cooldown * (100.0D - passiveReduction) / 100.0D);
        return Math.max(300, cooldown);
    }

    public static boolean hasProfile(String deityId) {
        return TICKS.containsKey(deityId);
    }

    public static int profileCount() {
        return TICKS.size();
    }

    public static Set<String> profiledDeityIds() {
        return TICKS.keySet();
    }
}
