package com.worldsbeyond.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Catalogue for category-shaped weapon grips and compatible magical inlays. */
public final class DungeonsCombatHandleRules {
    public record GripSpec(String id, String sourceItemId, String element,
                           String requiredMod, float damageScale) {}

    private static final List<GripSpec> GRIPS;
    private static final Map<String, GripSpec> BY_ID;
    private static final Map<String, GripSpec> BY_SOURCE;

    static {
        List<GripSpec> grips = new ArrayList<>();
        // Iron's Spells 'n Spellbooks: the nine schools documented for Minecraft 1.20.
        add(grips, "spell_fire", "minecraft:blaze_rod", "fire", "irons_spellbooks", 0.16F);
        add(grips, "spell_ice", "irons_spellbooks:frozen_bone", "ice", "irons_spellbooks", 0.14F);
        add(grips, "spell_lightning", "irons_spellbooks:lightning_bottle", "lightning", "irons_spellbooks", 0.18F);
        add(grips, "spell_holy", "irons_spellbooks:divine_pearl", "holy", "irons_spellbooks", 0.14F);
        add(grips, "spell_blood", "irons_spellbooks:blood_vial", "blood", "irons_spellbooks", 0.17F);
        add(grips, "spell_ender", "minecraft:ender_pearl", "ender", "irons_spellbooks", 0.15F);
        add(grips, "spell_evocation", "minecraft:emerald", "evocation", "irons_spellbooks", 0.14F);
        add(grips, "spell_void", "minecraft:echo_shard", "void", "irons_spellbooks", 0.18F);
        add(grips, "spell_poison", "minecraft:poisonous_potato", "poison", "irons_spellbooks", 0.12F);

        // Botania and ExtraBotany magical metals.
        add(grips, "botania_manasteel", "botania:manasteel_ingot", "nature", "botania", 0.12F);
        add(grips, "botania_terrasteel", "botania:terrasteel_ingot", "earth", "botania", 0.16F);
        add(grips, "extrabotany_photonium", "extrabotany:photonium_ingot", "radiance", "extrabotany", 0.18F);
        add(grips, "extrabotany_orichalcos", "extrabotany:orichalcos_ingot", "void", "extrabotany", 0.19F);

        // Eternal Tales materials already present in the mod's sheath-material catalogue.
        add(grips, "et_pyronzyte", "eternal_tales:pyronzyte_ingot", "fire", "eternal_tales", 0.18F);
        add(grips, "et_amber", "eternal_tales:amber", "radiance", "eternal_tales", 0.14F);
        add(grips, "et_ancienzyte", "eternal_tales:ancienzyte_ingot", "arcane", "eternal_tales", 0.17F);
        add(grips, "et_basalt_fiber", "eternal_tales:basalt_fiber", "earth", "eternal_tales", 0.10F);
        // Eternal Tales dimensional shards: elemental identities follow their source dimensions.
        add(grips, "et_ice_shard", "eternal_tales:ice_shard", "ice", "eternal_tales", 0.14F);
        add(grips, "et_cold_shard", "eternal_tales:cold_shard", "ice", "eternal_tales", 0.13F);
        add(grips, "et_ender_shard", "eternal_tales:ender_shard", "ender", "eternal_tales", 0.16F);
        add(grips, "et_nether_shard", "eternal_tales:nether_shard", "fire", "eternal_tales", 0.16F);
        add(grips, "et_terra_shard", "eternal_tales:terra_shard", "earth", "eternal_tales", 0.12F);
        add(grips, "et_comet_shard", "eternal_tales:comet_shard", "radiance", "eternal_tales", 0.16F);
        add(grips, "et_sea_prism", "eternal_tales:sea_prism", "water", "eternal_tales", 0.14F);

        GRIPS = List.copyOf(grips);
        Map<String, GripSpec> byId = new LinkedHashMap<>();
        Map<String, GripSpec> bySource = new LinkedHashMap<>();
        for (GripSpec grip : GRIPS) {
            byId.put(grip.id().toLowerCase(Locale.ROOT), grip);
            bySource.put(grip.sourceItemId().toLowerCase(Locale.ROOT), grip);
        }
        BY_ID = Collections.unmodifiableMap(byId);
        BY_SOURCE = Collections.unmodifiableMap(bySource);
    }

    private DungeonsCombatHandleRules() {}

    private static void add(List<GripSpec> list, String id, String sourceItemId,
                            String element, String requiredMod, float damageScale) {
        list.add(new GripSpec(id, sourceItemId, element, requiredMod, damageScale));
    }

    public static GripSpec byId(String id) {
        return id == null ? null : BY_ID.get(id.toLowerCase(Locale.ROOT));
    }

    public static GripSpec bySourceItem(String sourceItemId) {
        return sourceItemId == null ? null : BY_SOURCE.get(sourceItemId.toLowerCase(Locale.ROOT));
    }

    public static List<GripSpec> allGrips() { return GRIPS; }

    /** Reuse the same 33-category classifier as the existing weapon/sheath system. */
    public static String profileForTarget(String targetItemId) {
        if (targetItemId == null || targetItemId.isBlank()) return "";
        return WeaponDurabilitySystem.typeFor(targetItemId).id();
    }

    /** Accept the old generic handle only as a backwards-compatible fallback. */
    public static boolean matchesHandleProfile(String targetItemId, String handleProfileId) {
        if (handleProfileId == null || handleProfileId.isBlank()) return true;
        return profileForTarget(targetItemId).equalsIgnoreCase(handleProfileId);
    }
}
