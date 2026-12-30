package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class DivineEquipmentCatalogTest {
    private static final Set<String> WEAPON_IDS = Set.of(
        "fireblossom_rapier", "draconic_splitter", "ravens_bane", "ice_pike",
        "o_fortuna", "ionic_splitter", "umbranova", "devastator", "provocation",
        "excalibur", "the_devourer", "legionnaire_warlock_axe",
        "enderconic_scepter", "divine_scepter", "grimoire_staff",
        "insania_aeternus", "blossom_of_the_enchantress"
    );
    private static final Set<String> ARMOR_IDS = Set.of(
        "hazel", "blazeborne", "cryogenic_ruler", "creaking_sorcerer",
        "thunder_prowler", "ender_dragon", "flesh_mass", "alchemist_supreme",
        "seraph", "infestation", "pyrium", "pyrium_battlemage",
        "legionnaire_ruler", "legionnaire_commander", "mithril_battlemage",
        "fireblossom_battlemage", "atlas"
    );

    @Test
    void everyDeityReceivesExactlyOneHazenReward() {
        assertEquals(65, DivineEquipmentCatalog.all().size());
        Set<String> expected = DivineCatalog.all().stream()
            .map(DivineCatalog.Deity::id).collect(Collectors.toSet());
        Set<String> actual = DivineEquipmentCatalog.all().stream()
            .map(DivineEquipmentCatalog.Reward::deityId).collect(Collectors.toSet());
        assertEquals(expected, actual);
        assertEquals(65, actual.size());
    }

    @Test
    void catalogUsesOnlyVerifiedForge1201Items() {
        for (DivineEquipmentCatalog.Reward reward : DivineEquipmentCatalog.all()) {
            if (reward.type() == DivineEquipmentCatalog.RewardType.WEAPON) {
                assertEquals(1, reward.itemIds().size());
                assertTrue(WEAPON_IDS.contains(reward.itemIds().get(0)), reward.deityId());
            } else {
                assertEquals(4, reward.itemIds().size());
                String prefix = reward.rewardId().substring("armor:".length());
                assertTrue(ARMOR_IDS.contains(prefix), reward.deityId());
                assertEquals(List.of(prefix + "_helmet", prefix + "_chestplate",
                    prefix + "_leggings", prefix + "_boots"), reward.itemIds());
            }
        }
    }

    @Test
    void everyPatronHasAnIndividualEffectPair() {
        Set<String> pairs = new HashSet<>();
        Set<String> descriptions = new HashSet<>();
        for (DivineEquipmentCatalog.Reward reward : DivineEquipmentCatalog.all()) {
            assertNotEquals(reward.primaryEffect(), reward.secondaryEffect());
            String first = reward.primaryEffect().name();
            String second = reward.secondaryEffect().name();
            String pair = first.compareTo(second) < 0 ? first + "/" + second : second + "/" + first;
            assertTrue(pairs.add(pair), "Repeated unordered effect pair: " + pair);
            assertTrue(descriptions.add(reward.effectDescription()), "Repeated blessing: " + reward.deityId());
        }
        assertEquals(65, pairs.size());
        assertEquals(65, descriptions.size());
    }

    @Test
    void primaryBlessingMatchesPatronSpecialization() {
        for (DivineEquipmentCatalog.Reward reward : DivineEquipmentCatalog.all()) {
            DivineCatalog.Deity deity = DivineCatalog.byId(reward.deityId());
            assertNotNull(deity);
            assertTrue(preferredEffects(deity.focus()).contains(reward.primaryEffect()),
                "Primary blessing does not match focus for " + reward.deityId());
        }
    }

    private static List<DivineEquipmentCatalog.EffectType> preferredEffects(DivineCatalog.Focus focus) {
        return switch (focus) {
            case COMBAT -> List.of(DivineEquipmentCatalog.EffectType.POWER,
                DivineEquipmentCatalog.EffectType.HASTE, DivineEquipmentCatalog.EffectType.SWIFTNESS);
            case DEFENSE -> List.of(DivineEquipmentCatalog.EffectType.GUARD,
                DivineEquipmentCatalog.EffectType.ABSORPTION, DivineEquipmentCatalog.EffectType.FEATHERFALL);
            case MAGIC -> List.of(DivineEquipmentCatalog.EffectType.NIGHT_SIGHT,
                DivineEquipmentCatalog.EffectType.HASTE, DivineEquipmentCatalog.EffectType.FORTUNE);
            case RECOVERY -> List.of(DivineEquipmentCatalog.EffectType.REGENERATION,
                DivineEquipmentCatalog.EffectType.ABSORPTION, DivineEquipmentCatalog.EffectType.WATER_BREATH);
            case EXPLORATION -> List.of(DivineEquipmentCatalog.EffectType.SWIFTNESS,
                DivineEquipmentCatalog.EffectType.NIGHT_SIGHT, DivineEquipmentCatalog.EffectType.LEAP);
            case ELEMENTAL -> List.of(DivineEquipmentCatalog.EffectType.FIRE_WARD,
                DivineEquipmentCatalog.EffectType.WATER_BREATH, DivineEquipmentCatalog.EffectType.POWER);
            case BALANCED -> List.of(DivineEquipmentCatalog.EffectType.ABSORPTION,
                DivineEquipmentCatalog.EffectType.FORTUNE, DivineEquipmentCatalog.EffectType.SWIFTNESS);
        };
    }

    @Test
    void effectDescriptionNamesExactlyTheTwoAppliedBlessings() {
        for (DivineEquipmentCatalog.Reward reward : DivineEquipmentCatalog.all()) {
            String description = reward.effectDescription();
            assertTrue(description.startsWith("Активные эффекты: "), reward.deityId());
            assertTrue(description.contains(reward.primaryEffect().displayName()), reward.deityId());
            assertTrue(description.contains(reward.secondaryEffect().displayName()), reward.deityId());
        }
    }

    @Test
    void assignmentUsesFortyEightWeaponsAndSeventeenArmorSets() {
        assertEquals(48, DivineEquipmentCatalog.count(DivineEquipmentCatalog.RewardType.WEAPON));
        assertEquals(17, DivineEquipmentCatalog.count(DivineEquipmentCatalog.RewardType.ARMOR));
    }

    @Test
    void existingPatronRelicsRemainSeparate() {
        assertEquals(65, DivineArtifactCatalog.all().size());
        for (DivineEquipmentCatalog.Reward reward : DivineEquipmentCatalog.all()) {
            assertNotNull(DivineArtifactCatalog.byDeityId(reward.deityId()));
            assertEquals(reward.deityId() + "_relic",
                DivineArtifactCatalog.byDeityId(reward.deityId()).itemId());
        }
    }
}
