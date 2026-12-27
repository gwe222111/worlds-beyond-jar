#!/usr/bin/env python3
"""Generate 65 divine weapon 2D sprite models, pixel textures and Epic Fight datapack mappings."""
from pathlib import Path
import colorsys
import hashlib
import json
import re
import shutil
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
CATALOG = ROOT / "src/main/java/com/worldsbeyond/core/DivineWeaponCatalog.java"
OUT = ROOT / "build/generated/divine-weapons"
EPICFIED_OUT = ROOT / "build/generated/epicfied-compat"
EPICFIED_RESOURCEPACK_OUT = ROOT / "build/generated/epicfied-resourcepack/resources/worldsbeyond/epicfied"

# Keep this parser intentionally narrow: Java catalog is the single source of truth.
pattern = re.compile(
    r'new Definition\("([^"]+)",\s*"([^"]+)",\s*Archetype\.([A-Z_]+)\)'
)
source = CATALOG.read_text(encoding="utf-8")
weapons = pattern.findall(source)
if len(weapons) != 65:
    raise SystemExit(f"Expected 65 divine weapon definitions, found {len(weapons)}")

deity_source = (ROOT / "src/main/java/com/worldsbeyond/core/DivineCatalog.java").read_text(encoding="utf-8")
deity_ids = set(re.findall(r'deity\("([^"]+)"', deity_source))
weapon_ids = [entry[0] for entry in weapons]
if len(deity_ids) != 65 or set(weapon_ids) != deity_ids or len(set(weapon_ids)) != len(weapon_ids):
    missing = sorted(deity_ids - set(weapon_ids))
    unknown = sorted(set(weapon_ids) - deity_ids)
    raise SystemExit(f"Divine weapon catalog must match the 65 gods exactly; missing={missing}, unknown={unknown}")

ARCHETYPES = {
    "SWORD": {
        "type": "divine_sword", "category": "sword", "style": "one_hand",
        "collider": (3, (0.4, 0.4, 0.7), (0.0, 0.0, -0.35)),
        "combos": ["epicfight:biped/combat/sword_auto1", "epicfight:biped/combat/sword_auto2", "epicfight:biped/combat/sword_auto3",
                   "epicfight:biped/combat/sword_dash", "epicfight:biped/combat/sword_airslash"],
    },
    "GREATSWORD": {
        "type": "divine_greatsword", "category": "greatsword", "style": "two_hand",
        "collider": (3, (0.3, 0.5, 1.0), (0.0, 0.0, -1.2)),
        "combos": ["epicfight:biped/combat/greatsword_auto1", "epicfight:biped/combat/greatsword_auto2",
                   "epicfight:biped/combat/greatsword_dash", "epicfight:biped/combat/greatsword_airslash"],
    },
    "LONGSWORD": {
        "type": "divine_longsword", "category": "longsword", "style": "two_hand",
        "collider": (3, (0.2, 0.4, 0.85), (0.0, 0.0, -0.85)),
        "combos": ["epicfight:biped/combat/longsword_auto1", "epicfight:biped/combat/longsword_auto2",
                   "epicfight:biped/combat/longsword_auto3", "epicfight:biped/combat/longsword_dash",
                   "epicfight:biped/combat/longsword_airslash"],
    },
    "UCHIGATANA": {
        "type": "divine_uchigatana", "category": "uchigatana", "style": "two_hand",
        "collider": (5, (0.4, 0.4, 0.7), (0.0, 0.0, -0.7)),
        "combos": ["epicfight:biped/combat/uchigatana_auto1", "epicfight:biped/combat/uchigatana_auto2",
                   "epicfight:biped/combat/uchigatana_auto3", "epicfight:biped/combat/uchigatana_dash",
                   "epicfight:biped/combat/uchigatana_airslash"],
    },
    "TACHI": {
        "type": "divine_tachi", "category": "tachi", "style": "two_hand",
        "collider": (3, (0.2, 0.4, 1.05), (0.0, 0.0, -1.05)),
        "combos": ["epicfight:biped/combat/tachi_auto1", "epicfight:biped/combat/tachi_auto2",
                   "epicfight:biped/combat/tachi_auto3", "epicfight:biped/combat/tachi_dash",
                   "epicfight:biped/combat/longsword_airslash"],
    },
    "SPEAR": {
        "type": "divine_spear", "category": "spear", "style": "two_hand",
        "collider": (3, (0.6, 0.6, 1.0), (0.0, 0.0, -1.0)),
        "combos": ["epicfight:biped/combat/spear_twohand_auto1", "epicfight:biped/combat/spear_twohand_auto2",
                   "epicfight:biped/combat/spear_dash", "epicfight:biped/combat/spear_twohand_airslash"],
    },
    "STAFF": {
        "type": "divine_staff", "category": "spear", "style": "two_hand",
        "collider": (3, (0.6, 0.6, 1.0), (0.0, 0.0, -1.0)),
        "combos": ["epicfight:biped/combat/spear_twohand_auto1", "epicfight:biped/combat/spear_twohand_auto2",
                   "epicfight:biped/combat/spear_dash", "epicfight:biped/combat/spear_twohand_airslash"],
    },
    "DAGGER": {
        "type": "divine_dagger", "category": "dagger", "style": "one_hand",
        "collider": (3, (0.4, 0.4, 0.6), (0.0, 0.0, -0.1)),
        "combos": ["epicfight:biped/combat/dagger_auto1", "epicfight:biped/combat/dagger_auto2",
                   "epicfight:biped/combat/dagger_auto3", "epicfight:biped/combat/dagger_dash",
                   "epicfight:biped/combat/dagger_airslash"],
    },
    "SCYTHE": {
        "type": "divine_scythe", "category": "spear", "style": "two_hand",
        "collider": (3, (0.65, 0.65, 1.15), (0.0, 0.0, -1.05)),
        # Use the neutral Epic Fight spear family until the Extra scythe animation
        # can be used without its built-in innate skill.
        "combos": ["epicfight:biped/combat/spear_twohand_auto1",
                   "epicfight:biped/combat/spear_twohand_auto2",
                   "epicfight:biped/combat/spear_dash",
                   "epicfight:biped/combat/spear_twohand_airslash"],
    },
    "AXE": {
        "type": "divine_axe", "category": "axe", "style": "one_hand",
        "collider": (3, (0.4, 0.4, 0.55), (0.0, 0.0, -0.25)),
        "combos": ["epicfight:biped/combat/axe_auto1", "epicfight:biped/combat/axe_auto2",
                   "epicfight:biped/combat/axe_dash", "epicfight:biped/combat/axe_airslash"],
    },
}


# Optional SimplySwords Epicfied Core animation profile.
# IDs were verified against SEpicfied-Core-1.5.jar (Forge 1.20.1).
# This profile is packaged as a separate opt-in datapack so the base mod
# never references animation assets when the library is not installed.
EPICFIED_COMBOS = {
    "SWORD": [
        "reimportrob:biped/asanginxst_old_sword_auto1",
        "reimportrob:biped/asanginxst_old_sword_auto2",
        "reimportrob:biped/asanginxst_sword_airslash",
    ],
    "GREATSWORD": [
        "reimportrob:biped/asanginxst_greatsword_auto1",
        "reimportrob:biped/asanginxst_greatsword_twohand_auto_2",
        "reimportrob:biped/asanginxst_greatsword_dash",
        "reimportrob:biped/asanginxst_greatsword_airslash",
    ],
    "LONGSWORD": [
        "reimportrob:biped/asanginxst_greatsword_auto1",
        "reimportrob:biped/asanginxst_greatsword_twohand_auto_2",
        "reimportrob:biped/asanginxst_longsword_airslash",
    ],
    "UCHIGATANA": [
        "reimportrob:biped/cdmoveset_uchigatana_heavy1",
        "reimportrob:biped/cdmoveset_uchigatana_heavy2",
        "reimportrob:biped/cdmoveset_uchigatana_dash",
        "reimportrob:biped/asanginxst_katana_airslash",
    ],
    "TACHI": [
        "reimportrob:biped/cdmoveset_uchigatana_heavy1",
        "reimportrob:biped/cdmoveset_uchigatana_heavy2",
        "reimportrob:biped/asanginxst_tachi_dash",
        "reimportrob:biped/asanginxst_katana_airslash",
    ],
    "SPEAR": [
        "reimportrob:biped/asanginxst_heartpiercer",
        "reimportrob:biped/reascer_old_ruine_counterattack",
        "reimportrob:biped/asanginxst_spear_twohand_airslash",
    ],
    "STAFF": [
        "reimportrob:biped/reascer_old_staff_auto_1",
        "reimportrob:biped/reascer_old_staff_auto_2",
        "reimportrob:biped/reascer_old_staff_auto_3",
    ],
    "DAGGER": [
        "reimportrob:biped/asanginxst_dagger_auto1",
        "reimportrob:biped/asanginxst_dagger_auto2",
        "reimportrob:biped/asanginxst_dagger_auto3",
        "reimportrob:biped/asanginxst_dagger_airslash",
    ],
    "AXE": [
        "reimportrob:biped/asanginxst_axe_auto1",
        "reimportrob:biped/asanginxst_axe_auto2",
        "reimportrob:biped/asanginxst_axe_dash",
        "reimportrob:biped/asanginxst_axe_airslash",
    ],
}


# Flat 2D item display transforms. These are based on the matching Epic Fight
# 1.20.1 item models so the sprite grip aligns with the weapon's animated hand.
VANILLA_HANDHELD_DISPLAY = {
    "thirdperson_righthand": {
        "rotation": [0, -90, 55], "translation": [0, 4.0, 0.5],
        "scale": [0.85, 0.85, 0.85],
    },
    "thirdperson_lefthand": {
        "rotation": [0, 90, -55], "translation": [0, 4.0, 0.5],
        "scale": [0.85, 0.85, 0.85],
    },
    "firstperson_righthand": {
        "rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13],
        "scale": [0.68, 0.68, 0.68],
    },
    "firstperson_lefthand": {
        "rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13],
        "scale": [0.68, 0.68, 0.68],
    },
}

EPICFIGHT_ITEM_DISPLAY = {
    # Epic Fight's short-grip hand alignment, lengthened by our full-length sword sprite.
    "SWORD": {
        "thirdperson_righthand": {
            "scale": [1.0, 1.0, 1.0], "translation": [0.0, 2, 0.3],
            "rotation": [0, -90, 45],
        },
        "thirdperson_lefthand": {
            "scale": [1.0, 1.0, 1.0], "translation": [0.0, 2, 0.3],
            "rotation": [0, 90, -45],
        },
        "firstperson_righthand": {
            "translation": [2, 2.5, 0], "rotation": [50, 90, 0],
            "scale": [1.0, 1.0, 0.7],
        },
        "firstperson_lefthand": {
            "translation": [2, 2.5, 0], "rotation": [45, -90, 0],
            "scale": [1.0, 1.0, 0.7],
        },
    },
    "DAGGER": {
        "thirdperson_righthand": {
            "scale": [1, 1, 1], "translation": [0.0, 2, 0.3],
            "rotation": [0, -90, 45],
        },
        "thirdperson_lefthand": {
            "scale": [1, 1, 1], "translation": [0.0, 2, 0.3],
            "rotation": [0, 90, -45],
        },
        "firstperson_righthand": {
            "translation": [2, 2.5, 0], "rotation": [50, 90, 0],
            "scale": [1.0, 1.0, 0.7],
        },
        "firstperson_lefthand": {
            "translation": [2, 2.5, 0], "rotation": [45, -90, 0],
            "scale": [1.0, 1.0, 0.7],
        },
        "fixed": {"rotation": [0, 0, 90], "translation": [0, 0, 0]},
    },
    "GREATSWORD": {
        "thirdperson_righthand": {
            "rotation": [0, -90, 45], "translation": [0, 11.25, 0],
            "scale": [2, 2, 1],
        },
        "thirdperson_lefthand": {
            "rotation": [0, 90, -45], "translation": [0, 11.25, 0],
            "scale": [2, 2, 1],
        },
        "firstperson_righthand": {
            "rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13],
            "scale": [1.2, 1.2, 0.85],
        },
        "firstperson_lefthand": {
            "rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13],
            "scale": [1.2, 1.2, 0.85],
        },
        "fixed": {
            "rotation": [0, 0, 90], "translation": [0, 0, 0],
            "scale": [1.25, 1.25, 1.0],
        },
    },
    "LONGSWORD": {
        "thirdperson_righthand": {
            "rotation": [0, -90, 45], "translation": [0, 8.0, 2.0],
            "scale": [1.5, 1.5, 1],
        },
        "thirdperson_lefthand": {
            "rotation": [0, 90, -45], "translation": [0, 8.0, 2.0],
            "scale": [1.5, 1.5, 1],
        },
        "firstperson_righthand": {
            "rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13],
            "scale": [1.5, 1.5, 1],
        },
        "firstperson_lefthand": {
            "rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13],
            "scale": [1.5, 1.5, 1],
        },
        "fixed": {
            "translation": [0, 0, 0], "rotation": [0, 0, 90],
            "scale": [1.2, 1.2, 1.0],
        },
    },
    "SPEAR": {
        "thirdperson_righthand": {
            "scale": [2.5, 2.5, 1.0], "translation": [0.0, 2, 1.5],
            "rotation": [0, -90, 35],
        },
        "thirdperson_lefthand": {
            "scale": [2.5, 2.5, 1.0], "translation": [0.0, 2, 1.5],
            "rotation": [0, 90, -35],
        },
        "firstperson_righthand": {
            "translation": [2, 2.5, 0], "rotation": [50, 90, 0],
            "scale": [1.0, 1.0, 0.7],
        },
        "firstperson_lefthand": {
            "translation": [2, 2.5, 0], "rotation": [45, -90, 0],
            "scale": [1.0, 1.0, 0.7],
        },
        "fixed": {
            "translation": [0, 0, 0], "rotation": [0, 0, 90],
            "scale": [1.1, 1.1, 1.0],
        },
    },
    "UCHIGATANA": {
        "thirdperson_righthand": {
            "rotation": [0, -90, 55], "translation": [0, 14, -1.5],
            "scale": [2, 2, 0.85],
        },
        "thirdperson_lefthand": {
            "rotation": [0, 90, -55], "translation": [0, 14, -1.75],
            "scale": [2, 2, 0.85],
        },
        "firstperson_righthand": {
            "rotation": [0, -90, 25], "translation": [1.13, 9.2, 1.13],
            "scale": [1.7, 1.7, 0.85],
        },
        "firstperson_lefthand": {
            "rotation": [0, 90, -25], "translation": [1.13, 9.2, 1.13],
            "scale": [1.7, 1.7, 0.85],
        },
    },
    "TACHI": {
        "thirdperson_righthand": {
            "rotation": [20, -90, 55], "translation": [0, 11.5, 2.5],
            "scale": [1.875, 1.875, 0.85],
        },
        "thirdperson_lefthand": {
            "rotation": [20, 90, -55], "translation": [0, 11.5, 2.5],
            "scale": [1.875, 1.875, 0.85],
        },
        "firstperson_righthand": {
            "rotation": [0, -90, 25], "translation": [1.13, 9.2, 1.13],
            "scale": [1.875, 1.875, 0.85],
        },
        "firstperson_lefthand": {
            "rotation": [0, 90, -25], "translation": [1.13, 9.2, 1.13],
            "scale": [1.875, 1.875, 0.85],
        },
        "fixed": {
            "translation": [0.0, 0.0, 0], "rotation": [0, 180, 0],
            "scale": [1.2, 1.2, 1.0],
        },
    },
}

def write_png(path: Path, rgba_rows):
    raw = b"".join(b"\x00" + bytes(channel for pixel in row for channel in pixel) for row in rgba_rows)
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">2I5B", 32, 32, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)

def mix(color, other, factor):
    return tuple(round(color[i] * (1-factor) + other[i] * factor) for i in range(3))

def rgba_icon(weapon_id, archetype, index):
    digest = hashlib.sha256(weapon_id.encode("utf-8")).digest()
    hue = int.from_bytes(digest[:2], "big") / 65535.0
    base = tuple(round(v * 255) for v in colorsys.hsv_to_rgb(hue, 0.66, 0.78))
    dark = mix(base, (14, 17, 26), 0.56)
    light = mix(base, (255, 242, 188), 0.56)
    metal = (215, 191, 126)
    canvas = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]

    def pixel(x, y, color):
        if 0 <= x < 32 and 0 <= y < 32:
            canvas[y][x] = (*color, 255)

    def rect(x, y, w, h, color):
        for yy in range(y, y+h):
            for xx in range(x, x+w):
                pixel(xx, yy, color)

    def line(x0, y0, x1, y1, color, width=1):
        dx, dy = abs(x1-x0), -abs(y1-y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx + dy
        while True:
            for yy in range(y0-width+1, y0+width):
                for xx in range(x0-width+1, x0+width):
                    pixel(xx, yy, color)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x0 += sx
            if e2 <= dx:
                err += dx
                y0 += sy

    # Gold pommel and grip.
    rect(14, 25, 4, 3, metal)
    rect(15, 20, 2, 6, dark)
    rect(14, 22, 4, 1, light)

    if archetype in {"SWORD", "LONGSWORD", "UCHIGATANA", "TACHI", "GREATSWORD"}:
        width = 3 if archetype == "GREATSWORD" else 2
        line(16, 20, 16, 5, light, width)
        line(15, 20, 15, 6, base, 1)
        if archetype == "UCHIGATANA":
            line(11, 19, 21, 19, metal, 1)
            line(12, 18, 12, 20, light, 1)
        elif archetype == "TACHI":
            line(10, 19, 22, 19, metal, 1)
            pixel(16, 3, light)
        else:
            line(10, 19, 22, 19, metal, 1)
        line(16, 5, 16, 2, light, 1)
    elif archetype == "SCYTHE":
        line(17, 29, 17, 8, dark, 2)
        line(17, 9, 20, 5, metal, 2)
        line(20, 5, 25, 2, light, 2)
        line(25, 2, 29, 3, light, 2)
        line(29, 3, 27, 7, light, 2)
        line(27, 7, 23, 10, base, 2)
        line(23, 10, 18, 11, metal, 1)
        rect(15, 24, 4, 2, base)
    elif archetype in {"SPEAR", "STAFF"}:
        line(16, 27, 16, 3, dark, 2 if archetype == "STAFF" else 1)
        if archetype == "STAFF":
            rect(13, 2, 6, 3, metal)
            rect(14, 1, 4, 1, light)
            rect(13, 7, 6, 1, base)
        else:
            line(16, 1, 12, 7, light, 2)
            line(16, 1, 20, 7, light, 2)
            line(16, 1, 16, 10, metal, 1)
    elif archetype == "AXE":
        line(16, 27, 16, 5, dark, 2)
        rect(10, 5, 10, 3, metal)
        rect(8, 7, 4, 6, base)
        rect(10, 5, 2, 8, light)
        pixel(20, 6, light)
    elif archetype == "DAGGER":
        line(16, 23, 16, 7, dark, 2)
        line(16, 7, 12, 11, light, 2)
        line(16, 7, 20, 11, light, 2)
        line(16, 7, 16, 3, metal, 1)
    elif archetype == "BOW":
        line(16, 4, 22, 9, light, 1)
        line(22, 9, 22, 21, base, 2)
        line(22, 21, 16, 27, light, 1)
        line(16, 4, 16, 27, metal, 1)
        line(16, 16, 25, 16, light, 1)
    elif archetype == "TRIDENT":
        line(16, 28, 16, 6, dark, 2)
        line(16, 6, 9, 2, light, 2)
        line(16, 6, 23, 2, light, 2)
        line(16, 6, 16, 1, metal, 2)
        line(9, 2, 9, 10, base, 1)
        line(23, 2, 23, 10, base, 1)

    # Small deity-coloured jewel keeps same archetype silhouettes visually distinct.
    rect(14, 14 + (index % 3), 4, 3, light)
    pixel(15, 15 + (index % 3), base)
    return canvas

def weapon_capability(definition, archetype):
    if archetype == "BOW":
        ef_type = "epicfight:bow"
    elif archetype == "TRIDENT":
        # Preserve vanilla TridentItem throwing, but use the custom spear moveset.
        ef_type = "worldsbeyond:" + ARCHETYPES["SPEAR"]["type"]
    else:
        ef_type = "worldsbeyond:" + ARCHETYPES[archetype]["type"]
    impact = {
        "SWORD": 2.2, "GREATSWORD": 3.8, "LONGSWORD": 2.7,
        "UCHIGATANA": 2.2, "TACHI": 2.5, "SPEAR": 2.6,
        "STAFF": 2.0, "DAGGER": 1.4, "SCYTHE": 3.2, "AXE": 3.2,
        "BOW": 0.5, "TRIDENT": 3.0
    }[archetype]
    max_strikes = {
        "SWORD": 3, "GREATSWORD": 4, "LONGSWORD": 3, "UCHIGATANA": 3,
        "TACHI": 3, "SPEAR": 3, "STAFF": 2, "DAGGER": 2, "SCYTHE": 3, "AXE": 3,
        "BOW": 1, "TRIDENT": 3
    }[archetype]
    return {"type": ef_type, "attributes": {"common": {"impact": impact, "max_strikes": max_strikes}}}

def main():
    assets = OUT / "assets/worldsbeyond"
    data = OUT / "data/worldsbeyond"

    compat_weapons = []
    archetypes_used = set()

    for index, (deity_id, display_name, archetype) in enumerate(weapons):
        weapon_id = deity_id + "_divine_weapon"
        # Keep every divine weapon as a flat 2D sprite. Bows retain the vanilla
        # bow parent so pulling-state textures keep working; tridents intentionally
        # use generated 2D art rather than the vanilla builtin 3D trident model.
        parent_model = "item/bow" if archetype == "BOW" else "item/generated"
        item_display = EPICFIGHT_ITEM_DISPLAY.get(
            archetype,
            EPICFIGHT_ITEM_DISPLAY["SPEAR"] if archetype in {"STAFF", "SCYTHE", "TRIDENT"}
            else VANILLA_HANDHELD_DISPLAY
        )
        item_model = {
            "parent": parent_model,
            "textures": {"layer0": f"worldsbeyond:item/{weapon_id}"},
            "display": item_display,
        }
        required_hand_contexts = (
            "thirdperson_righthand", "thirdperson_lefthand",
            "firstperson_righthand", "firstperson_lefthand",
        )
        for context in required_hand_contexts:
            transform = item_display.get(context, {})
            for component in ("rotation", "translation", "scale"):
                vector = transform.get(component)
                if not isinstance(vector, list) or len(vector) != 3:
                    raise SystemExit(
                        f"{weapon_id} has an invalid 2D item transform: {context}.{component}"
                    )
        if parent_model not in {"item/generated", "item/bow"}:
            raise SystemExit(f"{weapon_id} must use a flat generated item model")
        model_file = assets / "models/item" / f"{weapon_id}.json"
        model_file.parent.mkdir(parents=True, exist_ok=True)
        model_file.write_text(json.dumps(item_model, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        write_png(assets / "textures/item" / f"{weapon_id}.png", rgba_icon(weapon_id, archetype, index))

        capability = weapon_capability(weapon_id, archetype)
        cap_file = data / "capabilities/weapons" / f"{weapon_id}.json"
        cap_file.parent.mkdir(parents=True, exist_ok=True)
        cap_file.write_text(json.dumps(capability, indent=2) + "\n", encoding="utf-8")
        compat_weapons.append({
            "target": f"worldsbeyond:{weapon_id}",
            "preset": capability["type"]
        })

        if archetype in ARCHETYPES:
            archetypes_used.add(archetype)

    for archetype in sorted(archetypes_used):
        spec = ARCHETYPES[archetype]
        number, size, center = spec["collider"]
        type_json = {
            "category": spec["category"],
            "collider": {"number": number, "size": list(size), "center": list(center)},
            "usable_in_offhand": spec["style"] == "one_hand",
            "can_lead_from_offhand": False,
            "styles": {"default": spec["style"], "cases": []},
            "combos": {spec["style"]: spec["combos"]}
            # Deliberately omit innate_skills: books own techniques and special moves.
        }
        type_file = data / "capabilities/weapons/types" / f"{spec['type'].split(':', 1)[-1]}.json"
        type_file.parent.mkdir(parents=True, exist_ok=True)
        type_file.write_text(json.dumps(type_json, indent=2) + "\n", encoding="utf-8")

    compat_doc = {
        "format": 1,
        "backend": "epicfight",
        "weapons": compat_weapons
    }
    compat_file = data / "compatlink/mappings/divine_weapons.json"
    compat_file.parent.mkdir(parents=True, exist_ok=True)
    compat_file.write_text(json.dumps(compat_doc, indent=2) + "\n", encoding="utf-8")

    # Optional override pack: only the type definitions are replaced. Weapon
    # identity, stats, item IDs, and CompatLink mappings remain in the base mod.
    # No Core assets or innate-skill JSON are copied into this output.
    EPICFIED_OUT.mkdir(parents=True, exist_ok=True)
    (EPICFIED_OUT / "pack.mcmeta").write_text(json.dumps({
        "pack": {
            "pack_format": 15,
            "description": "Worlds Beyond: optional SimplySwords Epicfied Core animation profile (Forge 1.20.1)"
        }
    }, indent=2) + "\n", encoding="utf-8")
    (EPICFIED_OUT / "README.txt").write_text(
        "Worlds Beyond - SimplySwords Epicfied Core animation profile\n"
        "Minecraft 1.20.1 / Forge\n\n"
        "Requirements: Worlds Beyond, Epic Fight 20.14.17+, and SimplySwords Epicfied Core 1.5.\n"
        "Install this ZIP as a datapack in the target world's datapacks folder, then run /reload.\n"
        "This pack only overrides Epic Fight weapon-type combo animation IDs. It does not\n"
        "copy or redistribute third-party animation assets and does not add innate skills.\n"
        "Scythes keep the neutral Epic Fight baseline because this Core release contains no\n"
        "dedicated scythe attack chain. Bows keep Epic Fight native presets. Tridents use\n"
        "the spear moveset while retaining their vanilla throwing behavior.\n",
        encoding="utf-8"
    )
    for archetype, combos in EPICFIED_COMBOS.items():
        spec = ARCHETYPES[archetype]
        number, size, center = spec["collider"]
        type_json = {
            "category": spec["category"],
            "collider": {"number": number, "size": list(size), "center": list(center)},
            "usable_in_offhand": spec["style"] == "one_hand",
            "can_lead_from_offhand": False,
            "styles": {"default": spec["style"], "cases": []},
            "combos": {spec["style"]: combos}
        }
        type_file = EPICFIED_OUT / "data/worldsbeyond/capabilities/weapons/types" / f"{spec['type'].split(':', 1)[-1]}.json"
        type_file.parent.mkdir(parents=True, exist_ok=True)
        type_file.write_text(json.dumps(type_json, indent=2) + "\n", encoding="utf-8")

    # Also stage the same pack inside the mod JAR as a Forge-discovered built-in datapack.
    # The standalone ZIP remains only as an intermediate build directory, not a user download.
    EPICFIED_RESOURCEPACK_OUT.mkdir(parents=True, exist_ok=True)
    shutil.copy2(EPICFIED_OUT / "pack.mcmeta", EPICFIED_RESOURCEPACK_OUT / "pack.mcmeta")
    shutil.copytree(EPICFIED_OUT / "data", EPICFIED_RESOURCEPACK_OUT / "data", dirs_exist_ok=True)

    print(f"Generated built-in Epicfied datapack overrides for {len(EPICFIED_COMBOS)} archetypes.")
    print(f"Generated {len(weapons)} divine weapons, {len(archetypes_used)} neutral Epic Fight weapon types, "
          f"{len(compat_weapons)} CompatLink mappings.")
if __name__ == "__main__":
    main()
