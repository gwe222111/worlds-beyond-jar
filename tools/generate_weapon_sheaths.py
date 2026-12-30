#!/usr/bin/env python3
"""Generate the complete weapon-type × sheath-material matrix and disposable paper sheath."""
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
    ("et_pyronzyte", "eternal_tales:pyronzyte_ingot"),
    ("et_amber", "eternal_tales:amber"),
    ("et_ancienzyte", "eternal_tales:ancienzyte_ingot"),
    ("et_basalt_fiber", "eternal_tales:basalt_fiber"),
    ("dac_bronze", "dungeons_and_combat:bronze_ingot"),
    ("dac_cursed_silk", "dungeons_and_combat:cursed_silk"),
    ("dac_crimson", "dungeons_and_combat:crimson_ingot"),
    ("spell_fire", "minecraft:blaze_rod"),
    ("spell_ice", "irons_spellbooks:frozen_bone"),
    ("spell_lightning", "irons_spellbooks:lightning_bottle"),
    ("spell_holy", "irons_spellbooks:divine_pearl"),
    ("spell_ender", "minecraft:ender_pearl"),
    ("spell_blood", "irons_spellbooks:blood_vial"),
    ("spell_evocation", "minecraft:emerald"),
    ("spell_nature", "minecraft:poisonous_potato"),
    ("spell_eldritch", "minecraft:echo_shard"),
    ("botania_manasteel", "botania:manasteel_ingot"),
    ("botania_terrasteel", "botania:terrasteel_ingot"),
    ("extrabotany_photonium", "extrabotany:photonium_ingot"),
    ("extrabotany_orichalcos", "extrabotany:orichalcos_ingot"),
]

WEAPON_TYPES = [
    ("longsword", "minecraft:iron_sword"),
    ("katana", "minecraft:iron_sword"),
    ("rapier", "minecraft:iron_sword"),
    ("cutlass", "minecraft:iron_sword"),
    ("sai", "minecraft:iron_nugget"),
    ("twinblade", "minecraft:iron_sword"),
    ("warglaive", "minecraft:iron_sword"),
    ("chakram", "minecraft:iron_nugget"),
    ("claymore", "minecraft:iron_sword"),
    ("greathammer", "minecraft:iron_ingot"),
    ("greataxe", "minecraft:iron_axe"),
    ("halberd", "minecraft:iron_axe"),
    ("spear", "minecraft:stick"),
    ("glaive", "minecraft:iron_sword"),
    ("scythe", "minecraft:iron_hoe"),
    ("hammer", "minecraft:iron_ingot"),
    ("dagger", "minecraft:iron_sword"),
    ("greatsword", "minecraft:iron_sword"),
    ("battleaxe", "minecraft:iron_axe"),
    ("mace", "minecraft:iron_ingot"),
    ("warhammer", "minecraft:iron_ingot"),
    ("staff", "minecraft:blaze_rod"),
    ("crossbow", "minecraft:crossbow"),
    ("bow", "minecraft:bow"),
    ("trident", "minecraft:trident"),
    ("fist", "minecraft:leather"),
    ("lance", "minecraft:stick"),
    ("pike", "minecraft:stick"),
    ("flail", "minecraft:chain"),
    ("whip", "minecraft:lead"),
    ("knife", "minecraft:iron_sword"),
    ("axe", "minecraft:iron_axe"),
    ("sword", "minecraft:iron_sword"),
]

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
    sheath_model = {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "minecraft:item/leather"},
    }
    recipes = OUT / "data/worldsbeyond/recipes"
    total = 0

    for weapon_id, weapon_token in WEAPON_TYPES:
        for material_id, ingredient in MATERIALS:
            item_id = f"weapon_sheath_{weapon_id}_{material_id}"
            write_json(assets / f"{item_id}.json", sheath_model)

            required_mods = {"weaversparadise"}
            for candidate in (ingredient, weapon_token):
                namespace = candidate.split(":", 1)[0]
                if namespace not in ("minecraft", "worldsbeyond"):
                    required_mods.add(namespace)
            material_mod = REQUIRED_MODS.get(material_id)
            if material_mod:
                required_mods.add(material_mod)

            recipe = {
                "type": "minecraft:crafting_shaped",
                "pattern": ["LFW", " M ", " S "],
                "key": {
                    "L": {"item": "minecraft:leather"},
                    "F": {"item": "weaversparadise:cotton_cloth"},
                    "W": {"item": weapon_token},
                    "M": {"item": ingredient},
                    "S": {"item": "minecraft:string"},
                },
                "result": {"item": f"worldsbeyond:{item_id}", "count": 1},
            }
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
            write_json(recipes / f"{item_id}.json", recipe)
            total += 1

    write_json(assets / "paper_weapon_sheath.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "minecraft:item/paper"},
    })
    write_json(recipes / "paper_weapon_sheath.json", {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": "minecraft:paper"}],
        "result": {"item": "worldsbeyond:paper_weapon_sheath", "count": 1},
    })
    print(f"Generated {total} permanent sheath variants and one disposable paper sheath.")
    if total != 1452:
        raise SystemExit(f"Expected 1452 variants, generated {total}.")

if __name__ == "__main__":
    main()
