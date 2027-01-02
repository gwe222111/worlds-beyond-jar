#!/usr/bin/env python3
"""Generate heated-metal items and the first Dungeons & Combat forging stage."""
from pathlib import Path
import json
import shutil
import struct
import sys
import zlib

ROOT = Path(sys.argv[1])
WEAPON_PROFILES = [
    "longsword", "katana", "rapier", "cutlass", "sai", "twinblade", "warglaive",
    "chakram", "claymore", "greathammer", "greataxe", "halberd", "spear", "glaive",
    "scythe", "hammer", "dagger", "greatsword", "battleaxe", "mace", "warhammer",
    "staff", "crossbow", "bow", "trident", "fist", "lance", "pike", "flail", "whip",
    "knife", "axe", "sword",
]
if len(WEAPON_PROFILES) != 33 or len(set(WEAPON_PROFILES)) != 33:
    raise SystemExit("Expected 33 unique weapon-handle profiles.")
METALS = [
    ("heated_dac_blazing_ingot", "dungeons_and_combat:blazing_ingot", "dungeons_and_combat"),
    ("heated_dac_blessed_gold_ingot", "dungeons_and_combat:blessed_gold_ingot", "dungeons_and_combat"),
    ("heated_dac_bronze_ingot", "dungeons_and_combat:bronze_ingot", "dungeons_and_combat"),
    ("heated_dac_crimson_ingot", "dungeons_and_combat:crimson_ingot", "dungeons_and_combat"),
    ("heated_dac_ebony_ingot", "dungeons_and_combat:ebony_ingot", "dungeons_and_combat"),
    ("heated_dac_molten_dark_steel_ingot", "dungeons_and_combat:molten_dark_steel_ingot", "dungeons_and_combat"),
    ("heated_dac_silver_ingot", "dungeons_and_combat:silver_ingot", "dungeons_and_combat"),
    ("heated_dac_steel_ingot", "dungeons_and_combat:steel_ingot", "dungeons_and_combat"),
    ("heated_dac_titanium_ingot", "dungeons_and_combat:titanium_ingot", "dungeons_and_combat"),
    ("heated_vanilla_copper_ingot", "minecraft:copper_ingot", None),
    ("heated_vanilla_iron_ingot", "minecraft:iron_ingot", None),
    ("heated_vanilla_gold_ingot", "minecraft:gold_ingot", None),
    ("heated_vanilla_netherite_ingot", "minecraft:netherite_ingot", None),
    ("heated_tohiro_cobalt_ingot", "tohiro_ores:cobalt_ingot", "tohiro_ores"),
    ("heated_tohiro_tin_ingot", "tohiro_ores:tin_ingot", "tohiro_ores"),
    ("heated_tohiro_wulfrum_ingot", "tohiro_ores:wulfrum_ingot", "tohiro_ores"),
    ("heated_aquaculture_neptunium_ingot", "aquaculture:neptunium_ingot", "aquaculture"),
    ("heated_iceandfire_dragonsteel_fire_ingot", "iceandfire:dragonsteel_fire_ingot", "iceandfire"),
    ("heated_iceandfire_dragonsteel_ice_ingot", "iceandfire:dragonsteel_ice_ingot", "iceandfire"),
    ("heated_iceandfire_dragonsteel_lightning_ingot", "iceandfire:dragonsteel_lightning_ingot", "iceandfire"),
    ("heated_worldsbeyond_sky_steel_ingot", "worldsbeyond:sky_steel_ingot", None),
    ("heated_worldsbeyond_ancient_steel_ingot", "worldsbeyond:ancient_steel_ingot", None),
    ("heated_worldsbeyond_runic_iron_ingot", "worldsbeyond:runic_iron_ingot", None),
    ("heated_worldsbeyond_void_metal_ingot", "worldsbeyond:void_metal_ingot", None),
    ("heated_worldsbeyond_dragon_steel_ingot", "worldsbeyond:dragon_steel_ingot", None),
    ("heated_worldsbeyond_divine_metal_ingot", "worldsbeyond:divine_metal_ingot", None),
]

if ROOT.exists():
    shutil.rmtree(ROOT)

def write_json(relative, data):
    path = ROOT / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def write_bytes(relative, data):
    path = ROOT / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)

def make_png(pixel_fn):
    width = height = 16
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for x in range(width):
            raw.extend(pixel_fn(x, y))
    def chunk(kind, payload):
        return struct.pack(">I", len(payload)) + kind + payload + struct.pack(">I", zlib.crc32(kind + payload) & 0xffffffff)
    return (b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + chunk(b"IEND", b""))

def heated_pixel(x, y):
    if (4 <= x <= 11 and 3 <= y <= 12) or (5 <= x <= 10 and 2 <= y <= 13):
        if y <= 5 and 5 <= x <= 10: return (255, 238, 120, 255)
        if 6 <= x <= 10 and 6 <= y <= 11: return (255, 120, 35, 255)
        return (184, 71, 34, 255)
    if 3 <= x <= 12 and y in (4, 11): return (70, 55, 53, 255)
    return (0, 0, 0, 0)

def pickaxe_head_pixel(x, y):
    if 2 <= x <= 13 and 3 <= y <= 5:
        if x in (2, 13) or y in (3, 5): return (72, 78, 87, 255)
        return (178, 185, 193, 255) if (x + y) % 3 else (115, 124, 134, 255)
    if 7 <= x <= 8 and 5 <= y <= 14:
        return (128, 83, 45, 255) if y < 12 else (93, 60, 35, 255)
    if x in (6, 9) and y == 6: return (72, 78, 87, 255)
    return (0, 0, 0, 0)

def handle_pixel(profile, x, y):
    """Render a compact, category-specific 16x16 grip silhouette."""
    seed = sum((index + 1) * ord(char) for index, char in enumerate(profile))
    wood = (118 + seed % 55, 72 + seed % 32, 38 + seed % 22, 255)
    dark = (48 + seed % 25, 34 + seed % 18, 27 + seed % 14, 255)
    wrap = (170 + seed % 45, 136 + seed % 36, 92 + seed % 30, 255)
    steel = (114, 132, 148, 255)
    bright = (202, 215, 224, 255)
    hafted = profile in {"spear", "pike", "lance", "trident", "glaive", "warglaive",
                         "halberd", "scythe", "staff", "greataxe", "battleaxe",
                         "greathammer", "warhammer"}
    compact = profile in {"dagger", "knife", "sai", "fist", "chakram"}
    if profile == "bow":
        if (5 <= x <= 10 and 3 <= y <= 13) or (4 <= x <= 11 and 5 <= y <= 11):
            return wood if y % 3 else dark
        if x in (4, 5, 10, 11) and 2 <= y <= 14: return steel
        if x in (6, 9) and y in (7, 8, 9): return wrap
        return (0, 0, 0, 0)
    if profile == "crossbow":
        if 2 <= x <= 13 and 3 <= y <= 5: return bright if y == 4 else steel
        if 6 <= x <= 9 and 5 <= y <= 14:
            return wrap if y in (8, 11) else wood
        return (0, 0, 0, 0)
    if hafted:
        if 6 <= x <= 9 and 1 <= y <= 14:
            if y in (1, 2, 13, 14): return bright if y in (1, 14) else steel
            if y in (5, 8, 11): return wrap
            return wood if (x + y + seed) % 4 else dark
        if profile in {"halberd", "greataxe", "battleaxe", "greathammer", "warhammer"}:
            if 4 <= x <= 11 and y == 2: return steel
        return (0, 0, 0, 0)
    if compact:
        if 5 <= x <= 10 and 7 <= y <= 13:
            return wrap if (x + y + seed) % 4 == 0 else wood
        if 4 <= x <= 11 and y in (7, 12): return steel
        if profile == "sai" and 3 <= x <= 12 and y == 6: return bright
        if profile == "chakram" and 4 <= x <= 11 and y == 5: return steel
        return (0, 0, 0, 0)
    # Sword family: diagonal handle with category-specific guard / wrap accents.
    if 4 <= x <= 11 and 7 <= y <= 13 and abs((x + y) - (15 + seed % 3)) <= 2:
        return wrap if (x + y + seed) % 4 == 0 else wood
    if 3 <= x <= 12 and y in (6, 7): return steel
    if 4 <= x <= 11 and y == 14: return bright
    if profile in {"katana", "cutlass"} and 5 <= x <= 10 and y in (8, 10): return wrap
    if profile in {"rapier", "twinblade"} and y == 6 and 2 <= x <= 13: return bright
    if profile == "flail" and 5 <= x <= 10 and 6 <= y <= 10: return steel if x in (5, 10) else wood
    if profile == "whip" and 7 <= x <= 8 and 4 <= y <= 12: return dark
    return (0, 0, 0, 0)


for heated_id, source_id, required_mod in METALS:
    recipe = {
        "type": "minecraft:blasting",
        "ingredient": {"item": source_id},
        "result": "worldsbeyond:" + heated_id,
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
    write_json("data/worldsbeyond/recipes/heating/" + heated_id + ".json", recipe)
    write_json("assets/worldsbeyond/models/item/" + heated_id + ".json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "worldsbeyond:item/heated_ingot"},
    })


# Single-use forging templates used by the anvil event.
template_recipes = {
    "dungeons_combat_blade_template": {
        "pattern": [" I ", " P "],
        "key": {"I": {"item": "minecraft:iron_ingot"}, "P": {"item": "minecraft:paper"}},
    },
    "dungeons_combat_pickaxe_template": {
        "pattern": ["I I", " P "],
        "key": {"I": {"item": "minecraft:iron_ingot"}, "P": {"item": "minecraft:paper"}},
    },
}
for template_id, recipe in template_recipes.items():
    write_json("data/worldsbeyond/recipes/" + template_id + ".json", {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": recipe["pattern"],
        "key": recipe["key"],
        "result": {"item": "worldsbeyond:" + template_id, "count": 1},
    })

# Handle templates require Dungeons & Combat linen cloth and are available only with that mod.
handle_template_recipes = {
    "dungeons_combat_weapon_handle_template": {
        "pattern": [" L ", " P ", " I "],
        "key": {
            "L": {"item": "dungeons_and_combat:linen_cloth"},
            "P": {"item": "minecraft:paper"},
            "I": {"item": "minecraft:iron_nugget"},
        },
    },
    "dungeons_combat_pickaxe_handle_template": {
        "pattern": ["LIL", " P "],
        "key": {
            "L": {"item": "dungeons_and_combat:linen_cloth"},
            "P": {"item": "minecraft:paper"},
            "I": {"item": "minecraft:iron_nugget"},
        },
    },
}
for template_id, recipe in handle_template_recipes.items():
    inner = {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": recipe["pattern"],
        "key": recipe["key"],
        "result": {"item": "worldsbeyond:" + template_id, "count": 1},
    }
    write_json("data/worldsbeyond/recipes/" + template_id + ".json", {
        "type": "forge:conditional",
        "recipes": [{
            "conditions": [{"type": "forge:mod_loaded", "modid": "dungeons_and_combat"}],
            "recipe": inner,
        }],
    })

# A blank weapon handle template can be infused with one supported magical material.
write_json("data/worldsbeyond/recipes/dungeons_combat_grip_template.json", {
    "type": "worldsbeyond:dungeons_combat_grip_template",
    "category": "misc",
})

# Component pairs are joined in a normal crafting grid only when their target IDs match.
write_json("data/worldsbeyond/recipes/dungeons_combat_assembly.json", {
    "type": "worldsbeyond:dungeons_combat_assembly",
    "category": "equipment",
})

models = {
    "dungeons_combat_blade": "worldsbeyond:item/sword_blade",
    "dungeons_combat_pickaxe_head": "worldsbeyond:item/dungeons_combat_pickaxe_head",
    "dungeons_combat_weapon_handle": "worldsbeyond:item/sword_hilt",
    "dungeons_combat_pickaxe_handle": "worldsbeyond:item/sword_hilt",
    "dungeons_combat_blade_template": "minecraft:item/paper",
    "dungeons_combat_pickaxe_template": "minecraft:item/iron_pickaxe",
    "dungeons_combat_weapon_handle_template": "minecraft:item/paper",
    "dungeons_combat_pickaxe_handle_template": "minecraft:item/paper",
}
for profile in WEAPON_PROFILES:
    handle_id = "dungeons_combat_weapon_handle_" + profile
    models[handle_id] = "worldsbeyond:item/" + handle_id

for name, texture in models.items():
    write_json("assets/worldsbeyond/models/item/" + name + ".json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": texture},
    })

write_bytes("assets/worldsbeyond/textures/item/heated_ingot.png", make_png(heated_pixel))
write_bytes("assets/worldsbeyond/textures/item/dungeons_combat_pickaxe_head.png", make_png(pickaxe_head_pixel))
for profile in WEAPON_PROFILES:
    write_bytes(
        "assets/worldsbeyond/textures/item/dungeons_combat_weapon_handle_" + profile + ".png",
        make_png(lambda x, y, profile=profile: handle_pixel(profile, x, y)),
    )
print("Generated 26 heated-metal variants, 33 shaped weapon handles, magical grip-template recipe, and final assembly recipe.")
