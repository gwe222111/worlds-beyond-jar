#!/usr/bin/env python3
"""Generate the complete weapon-type × sheath-material matrix and disposable paper sheath."""
from pathlib import Path
import json
import shutil
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build/generated/weapon-sheaths"

MATERIALS = [
    ("raw_hide", "minecraft:rabbit_hide"),
    ("leather", "minecraft:leather"),
    ("tanned_leather", "minecraft:leather_horse_armor"),
    ("studded_leather", "minecraft:iron_nugget"),
    ("wool", "minecraft:white_wool"),
    ("canvas", "minecraft:paper"),
    ("reinforced_canvas", "minecraft:flint"),
    ("copper", "minecraft:copper_ingot"),
    ("bronze", "minecraft:gold_nugget"),
    ("chainmail", "minecraft:chain"),
    ("iron", "minecraft:iron_ingot"),
    ("gold", "minecraft:gold_ingot"),
    ("silver", "minecraft:iron_horse_armor"),
    ("steel", "minecraft:netherite_scrap"),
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
    ("spell_eldritch", "minecraft:ghast_tear"),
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

MATERIAL_COLORS = {
    "raw_hide": (132, 84, 48), "leather": (145, 91, 52),
    "tanned_leather": (177, 115, 66), "studded_leather": (105, 68, 43),
    "wool": (190, 188, 171), "canvas": (167, 153, 125),
    "reinforced_canvas": (101, 105, 100), "copper": (185, 91, 48),
    "bronze": (158, 111, 58), "chainmail": (107, 119, 130),
    "iron": (139, 148, 157), "gold": (216, 174, 56),
    "silver": (186, 198, 208), "steel": (84, 101, 116),
    "obsidian": (62, 49, 82), "amethyst": (143, 89, 190),
    "prismarine": (51, 153, 151), "scute": (175, 157, 88),
    "phantom": (116, 87, 147), "quartz": (221, 214, 201),
    "diamond": (75, 211, 226), "netherite": (66, 57, 63),
    "echo_crystal": (80, 101, 151), "dragon_scale": (176, 55, 42),
    "et_pyronzyte": (202, 79, 37), "et_amber": (205, 143, 42),
    "et_ancienzyte": (83, 133, 119), "et_basalt_fiber": (79, 82, 88),
    "dac_bronze": (160, 105, 49), "dac_cursed_silk": (116, 53, 121),
    "dac_crimson": (150, 41, 58), "spell_fire": (207, 72, 35),
    "spell_ice": (103, 189, 225), "spell_lightning": (226, 205, 65),
    "spell_holy": (238, 224, 167), "spell_ender": (116, 68, 165),
    "spell_blood": (143, 32, 59), "spell_evocation": (78, 162, 98),
    "spell_nature": (87, 145, 65), "spell_eldritch": (81, 64, 112),
    "botania_manasteel": (73, 139, 183), "botania_terrasteel": (63, 154, 104),
    "extrabotany_photonium": (159, 191, 226), "extrabotany_orichalcos": (183, 142, 54),
}

DARK = (39, 29, 25, 255)
BRASS = (226, 188, 91, 255)

def _png_chunk(kind: bytes, data: bytes) -> bytes:
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

def write_png(path: Path, pixels):
    raw = b"".join(b"\\x00" + bytes(channel for pixel in row for channel in pixel) for row in pixels)
    payload = (b"\\x89PNG\\r\\n\\x1a\\n"
        + _png_chunk(b"IHDR", struct.pack(">2I5B", 16, 16, 8, 6, 0, 0, 0))
        + _png_chunk(b"IDAT", zlib.compress(raw, 9))
        + _png_chunk(b"IEND", b""))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(payload)

def _put(pixels, x, y, color):
    if 0 <= x < 16 and 0 <= y < 16:
        pixels[y][x] = color

def _line(pixels, start, end, color, width=1):
    x1, y1 = start
    x2, y2 = end
    steps = max(abs(x2 - x1), abs(y2 - y1), 1) * 2
    radius = max(0, width - 1) // 2
    for step in range(steps + 1):
        x = round(x1 + (x2 - x1) * step / steps)
        y = round(y1 + (y2 - y1) * step / steps)
        for dx in range(-radius, radius + 1):
            for dy in range(-radius, radius + 1):
                _put(pixels, x + dx, y + dy, color)

def _rect(pixels, x1, y1, x2, y2, color):
    for y in range(y1, y2 + 1):
        for x in range(x1, x2 + 1):
            _put(pixels, x, y, color)

def sheath_pixels(weapon_id, material_id):
    pixels = [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]
    base_rgb = MATERIAL_COLORS[material_id]
    base = (*base_rgb, 255)
    highlight = tuple(min(255, c + 48) for c in base_rgb) + (255,)
    shadow = tuple(max(0, c - 48) for c in base_rgb) + (255,)

    if weapon_id == "crossbow":
        _line(pixels, (3, 8), (13, 8), DARK, 4)
        _line(pixels, (4, 8), (12, 8), base, 2)
        _line(pixels, (5, 5), (11, 11), DARK, 2)
        _line(pixels, (5, 11), (11, 5), DARK, 2)
        _line(pixels, (8, 5), (8, 11), BRASS, 1)
    elif weapon_id == "bow":
        points = [(5, 14), (8, 12), (10, 9), (11, 6), (9, 2)]
        for a, b in zip(points, points[1:]):
            _line(pixels, a, b, DARK, 3)
            _line(pixels, a, b, base, 1)
        _line(pixels, (5, 14), (9, 2), BRASS, 1)
    elif weapon_id in {"spear", "pike", "lance", "staff", "trident"}:
        _line(pixels, (8, 14), (8, 3), DARK, 3)
        _line(pixels, (8, 14), (8, 4), base, 1)
        _line(pixels, (8, 3), (6, 6), DARK, 2)
        _line(pixels, (8, 3), (10, 6), DARK, 2)
        if weapon_id == "trident":
            _line(pixels, (8, 3), (5, 1), BRASS, 1)
            _line(pixels, (8, 3), (11, 1), BRASS, 1)
        else:
            _rect(pixels, 7, 2, 9, 3, highlight)
    elif weapon_id in {"axe", "battleaxe", "greataxe", "halberd", "greathammer", "warhammer", "hammer", "mace"}:
        _line(pixels, (4, 14), (10, 5), DARK, 3)
        _line(pixels, (4, 14), (10, 5), base, 1)
        _line(pixels, (8, 7), (12, 3), DARK, 4)
        _line(pixels, (8, 6), (12, 3), highlight, 2)
        _put(pixels, 9, 7, BRASS)
    elif weapon_id == "chakram":
        for point_a, point_b in [((5, 4),(11,4)),((11,4),(13,8)),((13,8),(10,12)),((10,12),(5,11)),((5,11),(3,7)),((3,7),(5,4))]:
            _line(pixels, point_a, point_b, DARK, 2)
        for point_a, point_b in [((5,4),(11,4)),((11,4),(13,8)),((13,8),(10,12)),((10,12),(5,11)),((5,11),(3,7)),((3,7),(5,4))]:
            _line(pixels, point_a, point_b, base, 1)
        _put(pixels, 8, 8, BRASS)
    elif weapon_id in {"fist", "sai"}:
        _rect(pixels, 4, 6, 11, 11, DARK)
        _rect(pixels, 5, 7, 10, 10, base)
        for x in (5, 7, 9):
            _rect(pixels, x, 4, x + 1, 6, highlight)
        _put(pixels, 8, 9, BRASS)
    else:
        short = weapon_id in {"dagger", "knife"}
        start, end = ((5, 12), (10, 6)) if short else ((3, 14), (12, 4))
        _line(pixels, start, end, DARK, 4 if not short else 3)
        _line(pixels, start, end, base, 2)
        _line(pixels, (start[0] + 1, start[1] - 1), (end[0], end[1] + 1), highlight, 1)
        gx, gy = end[0] - 1, end[1] + 1
        _line(pixels, (gx - 2, gy + 2), (gx + 2, gy - 2), BRASS, 2)
        _put(pixels, start[0], start[1], shadow)
    # A small metal throat and stitched rivets identify the sheath rather than a bare weapon.
    _put(pixels, 12, 4, BRASS)
    _put(pixels, 5, 12, highlight)
    return pixels

def paper_wrap_pixels():
    pixels = [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]
    paper = (226, 218, 190, 255)
    shadow = (133, 118, 91, 255)
    ink = (76, 64, 48, 255)
    _line(pixels, (4, 13), (11, 4), ink, 5)
    _line(pixels, (4, 13), (11, 4), paper, 3)
    _line(pixels, (5, 10), (9, 5), shadow, 1)
    _line(pixels, (3, 11), (7, 14), shadow, 1)
    _line(pixels, (8, 6), (12, 9), shadow, 1)
    return pixels

def main():
    # Clear previous generated recipes so removed legacy patterns cannot shadow the dynamic recipe.
    if OUT.exists():
        shutil.rmtree(OUT)

    assets = OUT / "assets/worldsbeyond/models/item"
    textures = OUT / "assets/worldsbeyond/textures/item"
    recipes = OUT / "data/worldsbeyond/recipes"
    total = 0

    # Every weapon/material pair gets a distinct model and category silhouette.
    for weapon_id, _ in WEAPON_TYPES:
        for material_id, ingredient in MATERIALS:
            item_id = f"weapon_sheath_{weapon_id}_{material_id}"
            write_json(assets / f"{item_id}.json", {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"worldsbeyond:item/{item_id}"},
            })
            write_png(textures / f"{item_id}.png", sheath_pixels(weapon_id, material_id))
            total += 1

    # Unique material tokens prevent duplicate recipe matches. The actual weapon is
    # supplied as a reusable pattern and returned intact by WeaponSheathCraftingRecipe.
    ingredient_ids = [ingredient for _, ingredient in MATERIALS]
    if len(ingredient_ids) != len(set(ingredient_ids)):
        raise SystemExit("Material crafting tokens must be unique to avoid recipe conflicts.")

    for material_id, ingredient in MATERIALS:
        required_mods = {"weaversparadise"}
        ingredient_namespace = ingredient.split(":", 1)[0]
        if ingredient_namespace not in ("minecraft", "worldsbeyond"):
            required_mods.add(ingredient_namespace)
        material_mod = REQUIRED_MODS.get(material_id)
        if material_mod:
            required_mods.add(material_mod)

        recipe = {
            "type": "worldsbeyond:weapon_sheath_crafting",
            "category": "misc",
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
        write_json(recipes / f"weapon_sheath_crafting_{material_id}.json", recipe)

    write_json(assets / "paper_weapon_sheath.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "worldsbeyond:item/paper_weapon_sheath"},
    })
    write_png(textures / "paper_weapon_sheath.png", paper_wrap_pixels())
    write_json(recipes / "paper_weapon_sheath.json", {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": "minecraft:paper"}],
        "result": {"item": "worldsbeyond:paper_weapon_sheath", "count": 1},
    })
    print(f"Generated {total} permanent sheath variants, 44 material recipes and one disposable paper sheath.")
    if total != 1452:
        raise SystemExit(f"Expected 1452 variants, generated {total}.")

if __name__ == "__main__":
    main()
