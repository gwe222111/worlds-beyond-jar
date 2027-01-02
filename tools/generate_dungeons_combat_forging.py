#!/usr/bin/env python3
"""Generate Dungeons & Combat forging recipes, component models and pixel-art textures."""
from pathlib import Path
import base64
import json
import sys

ROOT = Path(sys.argv[1])
METALS = [
    ("blazing_ingot", "dungeons_and_combat:blazing_ingot", "dungeons_and_combat"),
    ("blessed_gold_ingot", "dungeons_and_combat:blessed_gold_ingot", "dungeons_and_combat"),
    ("bronze_ingot", "dungeons_and_combat:bronze_ingot", "dungeons_and_combat"),
    ("crimson_ingot", "dungeons_and_combat:crimson_ingot", "dungeons_and_combat"),
    ("ebony_ingot", "dungeons_and_combat:ebony_ingot", "dungeons_and_combat"),
    ("molten_dark_steel_ingot", "dungeons_and_combat:molten_dark_steel_ingot", "dungeons_and_combat"),
    ("silver_ingot", "dungeons_and_combat:silver_ingot", "dungeons_and_combat"),
    ("steel_ingot", "dungeons_and_combat:steel_ingot", "dungeons_and_combat"),
    ("titanium_ingot", "dungeons_and_combat:titanium_ingot", "dungeons_and_combat"),
    ("copper_ingot", "minecraft:copper_ingot", None),
    ("iron_ingot", "minecraft:iron_ingot", None),
    ("gold_ingot", "minecraft:gold_ingot", None),
    ("netherite_ingot", "minecraft:netherite_ingot", None),
    ("cobalt_ingot", "tohiro_ores:cobalt_ingot", "tohiro_ores"),
    ("tin_ingot", "tohiro_ores:tin_ingot", "tohiro_ores"),
    ("wulfrum_ingot", "tohiro_ores:wulfrum_ingot", "tohiro_ores"),
    ("neptunium_ingot", "aquaculture:neptunium_ingot", "aquaculture"),
    ("dragonsteel_fire_ingot", "iceandfire:dragonsteel_fire_ingot", "iceandfire"),
    ("dragonsteel_ice_ingot", "iceandfire:dragonsteel_ice_ingot", "iceandfire"),
    ("dragonsteel_lightning_ingot", "iceandfire:dragonsteel_lightning_ingot", "iceandfire"),
    ("sky_steel_ingot", "worldsbeyond:sky_steel_ingot", None),
    ("ancient_steel_ingot", "worldsbeyond:ancient_steel_ingot", None),
    ("runic_iron_ingot", "worldsbeyond:runic_iron_ingot", None),
    ("void_metal_ingot", "worldsbeyond:void_metal_ingot", None),
    ("dragon_steel_ingot", "worldsbeyond:dragon_steel_ingot", None),
    ("divine_metal_ingot", "worldsbeyond:divine_metal_ingot", None),
]

def write_json(relative, data):
    path = ROOT / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def write_bytes(relative, data):
    path = ROOT / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)

for item_id, source_id, required_mod in METALS:
    recipe = {
        "type": "minecraft:blasting",
        "ingredient": {"item": source_id},
        "result": "worldsbeyond:heated_" + item_id,
        "experience": 0.1,
        "cookingtime": 100,
    }
    if required_mod:
        recipe = {
            "type": "forge:conditional",
            "recipes": [{
                "conditions": [{"type": "forge:mod_loaded", "modid": required_mod}],
                "recipe": recipe,
            }],
        }
    write_json("data/worldsbeyond/recipes/heating/heated_" + item_id + ".json", recipe)
    write_json("assets/worldsbeyond/models/item/heated_" + item_id + ".json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "worldsbeyond:item/heated_ingot"},
    })

part_recipe = {"type": "worldsbeyond:dungeons_combat_parts", "category": "equipment"}
write_json("data/worldsbeyond/recipes/dungeons_combat_disassembly.json", part_recipe)
write_json("data/worldsbeyond/recipes/dungeons_combat_reassembly.json", part_recipe)

models = {
    "dungeons_combat_weapon_part": "worldsbeyond:item/sword_blade",
    "dungeons_combat_weapon_handle": "worldsbeyond:item/sword_hilt",
    "dungeons_combat_pickaxe_head": "worldsbeyond:item/dungeons_combat_pickaxe_head",
    "dungeons_combat_pickaxe_handle": "worldsbeyond:item/sword_hilt",
}
for name, texture in models.items():
    write_json("assets/worldsbeyond/models/item/" + name + ".json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": texture},
    })

# Small, hand-authored 16x16 pixel-art icons. The hot ingot uses a bright orange
# core and dark outline; the pickaxe head is a separate forged steel component.
heated_png = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAA6UlEQVR42u2Rz0oCcRSFvzs2tLAhXQgJ6sJa1GJURAh8hdlF7+G6J5i17xGzm1cQghBqQBMckVFQcGFhLmLQn4uhP+YUBC09y8u93z3nXthL4opmPqvi6t5oIj8CVKOgSk6IXUxg1Q6hnoNsHiYjaI1x798AuBmstkDydatdTGBdKLguw1kdkiewnEK/BbcPuN2o3apoSDMQgIMdmx0Ns+3DcgVGGhZz6A3xOhpIlKzkhPE3eHdxfqQ4reqQMWC2wG+HPL3K7xG+Q7xnxeXxmrsXDTP1Ofx4pX/Y3wGoRkFJM5C/fGGvf9AGgglTu+BdCZYAAAAASUVORK5CYII="
)
pickaxe_png = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAAV0lEQVR42mNgGHRg37Hz//cdO/+fbM3Y2EQBXQPz/wU1Xf8LarrwGkLQYJhBFLkKmyEwzcjiDAwMDIz4DHH2CcYQn9BSxkiUATBDkPmXL5xkZBgFwxEAAPODOjlhimLaAAAAAElFTkSuQmCC"
)
write_bytes("assets/worldsbeyond/textures/item/heated_ingot.png", heated_png)
write_bytes("assets/worldsbeyond/textures/item/dungeons_combat_pickaxe_head.png", pickaxe_png)
print("Generated 26 heated-metal recipes/models, 2 reversible parts recipes, 4 component models and 2 textures.")
