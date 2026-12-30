#!/usr/bin/env python3
"""Generate shared vanilla-icon sheath models and recipes for vanilla and optional mod materials."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build/generated/weapon-sheaths"

MATERIALS = [
    ("raw_hide", "minecraft:rabbit_hide"),
    ("leather", "minecraft:leather"),
    ("tanned_leather", "minecraft:leather"),
    ("studded_leather", "minecraft:iron_nugget"),
    ("wool", "minecraft:white_wool"),
    ("canvas", "minecraft:white_wool"),
    ("reinforced_canvas", "minecraft:iron_nugget"),
    ("copper", "minecraft:copper_ingot"),
    ("bronze", "minecraft:copper_ingot"),
    ("chainmail", "minecraft:chain"),
    ("iron", "minecraft:iron_ingot"),
    ("gold", "minecraft:gold_ingot"),
    ("silver", "minecraft:iron_ingot"),
    ("steel", "minecraft:iron_ingot"),
    ("obsidian", "minecraft:obsidian"),
    ("amethyst", "minecraft:amethyst_shard"),
    ("prismarine", "minecraft:prismarine_shard"),
    ("scute", "minecraft:turtle_scute"),
    ("phantom", "minecraft:phantom_membrane"),
    ("quartz", "minecraft:quartz"),
    ("diamond", "minecraft:diamond"),
    ("netherite", "minecraft:netherite_ingot"),
    ("echo_crystal", "minecraft:echo_shard"),
    ("dragon_scale", "minecraft:dragon_breath"),
    # Eternal Tales material-inspired sheath variants.
    ("et_pyronzyte", "eternal_tales:pyronzyte_ingot"),
    ("et_amber", "eternal_tales:amber"),
    ("et_ancienzyte", "eternal_tales:ancienzyte_ingot"),
    ("et_basalt_fiber", "eternal_tales:basalt_fiber"),
    # Dungeons & Combat material-inspired variants.
    ("dac_bronze", "dungeons_and_combat:bronze_ingot"),
    ("dac_cursed_silk", "dungeons_and_combat:cursed_silk"),
    ("dac_crimson", "dungeons_and_combat:crimson_ingot"),
    # Iron's Spellbooks school focuses: one sheath for each of its nine schools.
    ("spell_fire", "minecraft:blaze_rod"),
    ("spell_ice", "irons_spellbooks:frozen_bone"),
    ("spell_lightning", "irons_spellbooks:lightning_bottle"),
    ("spell_holy", "irons_spellbooks:divine_pearl"),
    ("spell_ender", "minecraft:ender_pearl"),
    ("spell_blood", "irons_spellbooks:blood_vial"),
    ("spell_evocation", "minecraft:emerald"),
    ("spell_nature", "minecraft:poisonous_potato"),
    ("spell_eldritch", "minecraft:echo_shard"),
    # Botania and ExtraBotany mana materials.
    ("botania_manasteel", "botania:manasteel_ingot"),
    ("botania_terrasteel", "botania:terrasteel_ingot"),
    ("extrabotany_photonium", "extrabotany:photonium_ingot"),
    ("extrabotany_orichalcos", "extrabotany:orichalcos_ingot"),
]


# Keep these recipes gated by their owning mod even when their ingredients
# happen to use a vanilla item (for example Fire/Evocation sheaths).
REQUIRED_MODS = {
    "spell_fire": "irons_spellbooks",
    "spell_evocation": "irons_spellbooks",
    "spell_nature": "irons_spellbooks",
    "spell_ender": "irons_spellbooks",
    "spell_eldritch": "irons_spellbooks",
}


def write_json(path: Path, payload):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")


def main():
    assets = OUT / "assets/worldsbeyond/models/item"
    # Temporary vanilla icons only: no custom textures, back models or animation assets.
    sheath_model = {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "minecraft:item/leather"},
    }
    for material_id, _ in MATERIALS:
        write_json(assets / f"weapon_sheath_{material_id}.json", sheath_model)
    recipes = OUT / "data/worldsbeyond/recipes"
    for material_id, ingredient in MATERIALS:
        required_mods = {"weaversparadise"}
        ingredient_namespace = ingredient.split(":", 1)[0]
        if ingredient_namespace not in ("minecraft", "worldsbeyond"):
            required_mods.add(ingredient_namespace)
        material_mod = REQUIRED_MODS.get(material_id)
        if material_mod:
            required_mods.add(material_mod)

        recipe = {
            "type": "minecraft:crafting_shaped",
            "pattern": ["LFL", " M ", " S "],
            "key": {
                "L": {"item": "minecraft:leather"},
                "S": {"item": "minecraft:string"},
                "F": {"item": "weaversparadise:cotton_cloth"},
                "M": {"item": ingredient},
            },
            "result": {"item": f"worldsbeyond:weapon_sheath_{material_id}", "count": 1},
        }
        # The real textile is supplied by Weavers Paradise. Optional material
        # integrations remain gated as well, without introducing compile-time links.
        recipe = {
            "type": "forge:conditional",
            "recipes": [{
                "conditions": [
                    {"type": "forge:mod_loaded", "modid": modid}
                    for modid in sorted(required_mods)
                ],
                "recipe": recipe,
            }],
        }
        write_json(recipes / f"weapon_sheath_{material_id}.json", recipe)
    print(f"Generated {len(MATERIALS)} material sheath models and {len(MATERIALS)} recipes.")


if __name__ == "__main__":
    main()
