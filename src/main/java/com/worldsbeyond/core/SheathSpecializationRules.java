package com.worldsbeyond.core;

/** Pure mapping between accepted anvil materials and the special sheath effect they unlock. */
public final class SheathSpecializationRules {
    private SheathSpecializationRules() {}

    public static String specialTypeFor(String registryId) {
        if (registryId == null) return "";
        return switch (registryId) {
            case "minecraft:echo_shard", "worldsbeyond:runic_iron_ingot" -> "runic";
            case "minecraft:wither_rose", "worldsbeyond:void_metal_ingot" -> "cursed";
            case "minecraft:gold_block", "worldsbeyond:divine_metal_ingot" -> "royal";
            case "minecraft:blaze_powder", "worldsbeyond:dragon_steel_ingot" -> "elemental_fire";
            case "minecraft:packed_ice" -> "elemental_ice";
            case "minecraft:lightning_rod", "worldsbeyond:sky_steel_ingot" -> "elemental_lightning";
            case "minecraft:moss_block" -> "elemental_nature";
            default -> "";
        };
    }
}
