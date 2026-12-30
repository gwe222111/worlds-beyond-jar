#!/usr/bin/env python3
"""Generate texture-free sheath item models and their recipes."""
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
]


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
    write_json(assets / "weapon_sheath.json", sheath_model)
    for material_id, _ in MATERIALS:
        write_json(assets / f"weapon_sheath_{material_id}.json", sheath_model)
    write_json(assets / "sharpening_stone.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "minecraft:item/flint"},
    })

    recipes = OUT / "data/worldsbeyond/recipes"
    for material_id, ingredient in MATERIALS:
        write_json(recipes / f"weapon_sheath_{material_id}.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": ["LSL", " M ", " S "],
            "key": {
                "L": {"item": "minecraft:leather"},
                "S": {"item": "minecraft:string"},
                "M": {"item": ingredient},
            },
            "result": {"item": f"worldsbeyond:weapon_sheath_{material_id}", "count": 1},
        })
    write_json(recipes / "sharpening_stone.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": [" S ", "SIS", " F "],
        "key": {
            "S": {"item": "minecraft:stone"},
            "I": {"item": "minecraft:iron_ingot"},
            "F": {"item": "minecraft:flint"},
        },
        "result": {"item": "worldsbeyond:sharpening_stone", "count": 1},
    })
    print(f"Generated {len(MATERIALS)} material sheaths, 1 sharpening stone model and {len(MATERIALS) + 1} recipes.")


if __name__ == "__main__":
    main()
