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
deity_pantheon_pattern = re.compile(
    r'deity\("([^"]+)",\s*"[^"]+",\s*Pantheon\.([A-Z_]+)'
)
DEITY_PANTHEONS = dict(deity_pantheon_pattern.findall(deity_source))
if set(DEITY_PANTHEONS) != deity_ids:
    raise SystemExit("Every deity must map to exactly one recognized pantheon before generating its weapon art")

# The base leather/wrap tint, gemstone colour and fittings now follow the canonical
# pantheon identity rather than an unrelated random hue. A small deity-specific
# variation is layered over these families so all 65 weapons remain individual.
PANTHEON_ART_PALETTES = {
    "GREEK": {
        "base": (40, 78, 124), "accent": (72, 185, 222), "gold": (205, 157, 65),
    },
    "NORSE": {
        "base": (47, 76, 91), "accent": (120, 222, 226), "gold": (178, 197, 194),
    },
    "EGYPTIAN": {
        "base": (115, 77, 42), "accent": (52, 205, 183), "gold": (221, 170, 61),
    },
    "JAPANESE": {
        "base": (76, 30, 43), "accent": (211, 57, 69), "gold": (225, 176, 88),
    },
    "SLAVIC": {
        "base": (43, 76, 49), "accent": (210, 165, 63), "gold": (188, 135, 57),
    },
    "CELTIC": {
        "base": (35, 83, 63), "accent": (83, 202, 130), "gold": (190, 132, 75),
    },
    "CHINESE": {
        "base": (34, 91, 77), "accent": (210, 58, 55), "gold": (232, 187, 67),
    },
    "HINDU": {
        "base": (74, 47, 103), "accent": (244, 153, 55), "gold": (226, 177, 69),
    },
    "AZTEC": {
        "base": (42, 69, 58), "accent": (54, 194, 171), "gold": (215, 143, 49),
    },
    "MESOPOTAMIAN": {
        "base": (41, 58, 105), "accent": (214, 174, 77), "gold": (218, 180, 90),
    },
    "POLYNESIAN": {
        "base": (27, 85, 121), "accent": (233, 112, 88), "gold": (219, 171, 90),
    },
}
weapon_ids = [entry[0] for entry in weapons]
if len(deity_ids) != 65 or set(weapon_ids) != deity_ids or len(set(weapon_ids)) != len(weapon_ids):
    missing = sorted(deity_ids - set(weapon_ids))
    unknown = sorted(set(weapon_ids) - deity_ids)
    raise SystemExit(f"Divine weapon catalog must match the 65 gods exactly; missing={missing}, unknown={unknown}")

# Physical baseline dimensions are expressed in metres (1 metre ~= 1 Minecraft block).
# Epic Fight collider size values are HALF-EXTENTS, not full width/height/length.
# strike_m is the active cutting/thrusting length measured from the weapon grip joint.
REAL_WEAPON_DIMENSIONS = {
    "SWORD":       {"overall_m": 0.84, "visual_width_m": 0.24, "strike_m": 0.72, "collider_half_width_m": 0.10, "collider_half_height_m": 0.08, "samples": 3, "visual_mode": "blade", "anchor_y": 24},
    "GREATSWORD":  {"overall_m": 1.45, "visual_width_m": 0.35, "strike_m": 1.10, "collider_half_width_m": 0.13, "collider_half_height_m": 0.10, "samples": 4, "visual_mode": "blade", "anchor_y": 24},
    "LONGSWORD":   {"overall_m": 1.15, "visual_width_m": 0.26, "strike_m": 0.88, "collider_half_width_m": 0.11, "collider_half_height_m": 0.08, "samples": 3, "visual_mode": "blade", "anchor_y": 24},
    "UCHIGATANA":  {"overall_m": 1.20, "visual_width_m": 0.20, "strike_m": 0.80, "collider_half_width_m": 0.08, "collider_half_height_m": 0.06, "samples": 5, "visual_mode": "blade", "anchor_y": 24},
    "TACHI":       {"overall_m": 1.20, "visual_width_m": 0.24, "strike_m": 0.95, "collider_half_width_m": 0.10, "collider_half_height_m": 0.075, "samples": 3, "visual_mode": "blade", "anchor_y": 24},
    "SPEAR":       {"overall_m": 2.15, "visual_width_m": 0.20, "strike_m": 1.05, "collider_half_width_m": 0.09, "collider_half_height_m": 0.09, "samples": 4, "visual_mode": "center", "anchor_y": 20},
    "STAFF":       {"overall_m": 1.85, "visual_width_m": 0.26, "strike_m": 0.85, "collider_half_width_m": 0.11, "collider_half_height_m": 0.09, "samples": 3, "visual_mode": "center", "anchor_y": 20},
    "DAGGER":      {"overall_m": 0.42, "visual_width_m": 0.14, "strike_m": 0.30, "collider_half_width_m": 0.06, "collider_half_height_m": 0.05, "samples": 3, "visual_mode": "blade", "anchor_y": 25},
    "SCYTHE":      {"overall_m": 2.00, "visual_width_m": 0.55, "strike_m": 1.05, "collider_half_width_m": 0.14, "collider_half_height_m": 0.10, "samples": 4, "visual_mode": "center", "anchor_y": 20},
    "AXE":         {"overall_m": 0.82, "visual_width_m": 0.36, "strike_m": 0.58, "collider_half_width_m": 0.12, "collider_half_height_m": 0.09, "samples": 3, "visual_mode": "center", "anchor_y": 20},
    "BOW":         {"overall_m": 0.85, "visual_width_m": 0.42, "strike_m": None, "collider_half_width_m": None, "collider_half_height_m": None, "samples": 1, "visual_mode": "none", "anchor_y": 16},
    "TRIDENT":     {"overall_m": 2.00, "visual_width_m": 0.30, "strike_m": 0.95, "collider_half_width_m": 0.10, "collider_half_height_m": 0.08, "samples": 4, "visual_mode": "center", "anchor_y": 20},
}

def weapon_collider(archetype):
    profile = REAL_WEAPON_DIMENSIONS[archetype]
    strike_length = profile["strike_m"]
    if strike_length is None:
        return None
    half_length = round(strike_length / 2.0, 4)
    return (
        profile["samples"],
        (profile["collider_half_width_m"], profile["collider_half_height_m"], half_length),
        (0.0, 0.0, -half_length),
    )

ARCHETYPES = {
    "SWORD": {
        "type": "divine_sword", "category": "sword", "style": "one_hand",
        "collider": weapon_collider("SWORD"),
        "combos": ["epicfight:biped/combat/sword_auto1", "epicfight:biped/combat/sword_auto2", "epicfight:biped/combat/sword_auto3",
                   "epicfight:biped/combat/sword_dash", "epicfight:biped/combat/sword_airslash"],
    },
    "GREATSWORD": {
        "type": "divine_greatsword", "category": "greatsword", "style": "two_hand",
        "collider": weapon_collider("GREATSWORD"),
        "combos": ["epicfight:biped/combat/greatsword_auto1", "epicfight:biped/combat/greatsword_auto2",
                   "epicfight:biped/combat/greatsword_dash", "epicfight:biped/combat/greatsword_airslash"],
    },
    "LONGSWORD": {
        "type": "divine_longsword", "category": "longsword", "style": "two_hand",
        "collider": weapon_collider("LONGSWORD"),
        "combos": ["epicfight:biped/combat/longsword_auto1", "epicfight:biped/combat/longsword_auto2",
                   "epicfight:biped/combat/longsword_auto3", "epicfight:biped/combat/longsword_dash",
                   "epicfight:biped/combat/longsword_airslash"],
    },
    "UCHIGATANA": {
        "type": "divine_uchigatana", "category": "uchigatana", "style": "two_hand",
        "collider": weapon_collider("UCHIGATANA"),
        "combos": ["epicfight:biped/combat/uchigatana_auto1", "epicfight:biped/combat/uchigatana_auto2",
                   "epicfight:biped/combat/uchigatana_auto3", "epicfight:biped/combat/uchigatana_dash",
                   "epicfight:biped/combat/uchigatana_airslash"],
    },
    "TACHI": {
        "type": "divine_tachi", "category": "tachi", "style": "two_hand",
        "collider": weapon_collider("TACHI"),
        "combos": ["epicfight:biped/combat/tachi_auto1", "epicfight:biped/combat/tachi_auto2",
                   "epicfight:biped/combat/tachi_auto3", "epicfight:biped/combat/tachi_dash",
                   "epicfight:biped/combat/longsword_airslash"],
    },
    "SPEAR": {
        "type": "divine_spear", "category": "spear", "style": "two_hand",
        "collider": weapon_collider("SPEAR"),
        "combos": ["epicfight:biped/combat/spear_twohand_auto1", "epicfight:biped/combat/spear_twohand_auto2",
                   "epicfight:biped/combat/spear_dash", "epicfight:biped/combat/spear_twohand_airslash"],
    },
    "STAFF": {
        "type": "divine_staff", "category": "spear", "style": "two_hand",
        "collider": weapon_collider("STAFF"),
        "combos": ["epicfight:biped/combat/spear_twohand_auto1", "epicfight:biped/combat/spear_twohand_auto2",
                   "epicfight:biped/combat/spear_dash", "epicfight:biped/combat/spear_twohand_airslash"],
    },
    "DAGGER": {
        "type": "divine_dagger", "category": "dagger", "style": "one_hand",
        "collider": weapon_collider("DAGGER"),
        "combos": ["epicfight:biped/combat/dagger_auto1", "epicfight:biped/combat/dagger_auto2",
                   "epicfight:biped/combat/dagger_auto3", "epicfight:biped/combat/dagger_dash",
                   "epicfight:biped/combat/dagger_airslash"],
    },
    "SCYTHE": {
        "type": "divine_scythe", "category": "spear", "style": "two_hand",
        "collider": weapon_collider("SCYTHE"),
        # Use the neutral Epic Fight spear family until the Extra scythe animation
        # can be used without its built-in innate skill.
        "combos": ["epicfight:biped/combat/spear_twohand_auto1",
                   "epicfight:biped/combat/spear_twohand_auto2",
                   "epicfight:biped/combat/spear_dash",
                   "epicfight:biped/combat/spear_twohand_airslash"],
    },
    "AXE": {
        "type": "divine_axe", "category": "axe", "style": "one_hand",
        "collider": weapon_collider("AXE"),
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
    # These are the hand/display transforms from the matching Epic Fight 1.20.1
    # weapon models. Do not invent a shared offset: the grip pivot differs by type.
    # SWORD and AXE intentionally use VANILLA_HANDHELD_DISPLAY below.
    "DAGGER": {
        "thirdperson_righthand": {
            "scale": [1, 1, 1.0], "translation": [0.0, 2, 0.3],
            "rotation": [0, -90, 45],
        },
        "thirdperson_lefthand": {
            "scale": [1, 1, 1.0], "translation": [0.0, 2, 0.3],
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
        # Screenshot-calibrated third-person roll; upstream translation/scale stay intact.
        "thirdperson_righthand": {
            "rotation": [0, -90, 55], "translation": [0, 8.0, 2.0],
            "scale": [1.5, 1.5, 1],
        },
        "thirdperson_lefthand": {
            "rotation": [0, 90, -55], "translation": [0, 8.0, 2.0],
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
    height = len(rgba_rows)
    width = len(rgba_rows[0]) if height else 0
    if width == 0 or any(len(row) != width for row in rgba_rows):
        raise SystemExit(f"Cannot write malformed image rows to {path}")
    if any(len(pixel) != 4 for row in rgba_rows for pixel in row):
        raise SystemExit(f"Expected RGBA pixels while writing {path}")
    raw = b"".join(b"\x00" + bytes(channel for pixel in row for channel in pixel) for row in rgba_rows)
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">2I5B", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)

def weapon_sheath_icon(style="sword"):
    """Build a 64px archetype-specific back rig / scabbard sprite."""
    canvas = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]
    outline = (15, 13, 17)
    leather = (77, 42, 27)
    leather_light = (127, 74, 42)
    leather_dark = (43, 26, 22)
    steel = (118, 135, 151)
    steel_light = (202, 211, 218)
    gold = (202, 151, 59)
    gold_light = (255, 220, 126)

    def put(x, y, color):
        if 0 <= x < 32 and 0 <= y < 32:
            canvas[y][x] = (*color, 255)

    def line(x0, y0, x1, y1, color, width=1):
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx + dy
        while True:
            for yy in range(y0 - width + 1, y0 + width):
                for xx in range(x0 - width + 1, x0 + width):
                    put(xx, yy, color)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x0 += sx
            if e2 <= dx:
                err += dx
                y0 += sy

    def rect(x0, y0, x1, y1, color):
        for yy in range(y0, y1 + 1):
            for xx in range(x0, x1 + 1):
                put(xx, yy, color)

    def body(y0, y1, half, curve=0, taper=0):
        for y in range(y0, y1 + 1):
            local_half = max(1, half - max(0, y - (y1 - taper)) if taper else half)
            shift = round(curve * (y - y0) / max(1, y1 - y0))
            cx = 16 + shift
            for x in range(cx - local_half - 1, cx + local_half + 2):
                put(x, y, outline)
            for x in range(cx - local_half, cx + local_half + 1):
                put(x, y, leather_dark if x <= cx - local_half + 1 else leather)
            put(cx - 1, y, leather_light)

    def band(y, width=5, colour=gold):
        rect(16 - width, y - 1, 16 + width, y + 1, outline)
        rect(16 - width + 1, y, 16 + width - 1, y, colour)
        put(16 - width + 1, y - 1, gold_light)
        put(16 + width - 1, y + 1, steel)

    if style == "katana":
        # Curved lacquered saya with a wide mouth, cord and guard stop.
        body(5, 29, 3, curve=2, taper=5)
        for y in (6, 8, 24, 27):
            x = 16 + round(2 * (y - 5) / 24)
            line(x - 4, y, x + 4, y, outline, 1)
            line(x - 3, y, x + 3, y, gold if y in (6, 27) else leather_light)
        line(10, 5, 22, 5, outline, 2)
        line(11, 5, 21, 5, gold_light, 1)
        line(20, 7, 24, 12, gold, 1)
        line(24, 12, 21, 16, gold, 1)
    elif style == "greatsword":
        # Broad reinforced scabbard with paired straps and heavy throat plates.
        body(3, 30, 5, taper=4)
        band(8, 7, steel)
        band(21, 7, gold)
        rect(10, 4, 12, 7, outline)
        rect(11, 5, 11, 6, gold)
        line(11, 12, 20, 12, leather_light, 1)
        line(11, 17, 20, 17, leather_dark, 1)
    elif style == "dagger":
        # Short compact sheath with a broad throat and a belt clip.
        body(11, 28, 2, taper=4)
        band(13, 5, steel)
        band(24, 4, gold)
        rect(9, 6, 13, 10, outline)
        rect(10, 7, 12, 9, steel)
        line(12, 8, 20, 4, gold_light, 1)
    elif style == "polearm":
        # Long shaft sling, two locking loops and a padded shoulder strap.
        body(2, 30, 2)
        band(5, 5, steel)
        band(14, 4, gold)
        band(26, 5, steel)
        line(9, 7, 22, 12, outline, 2)
        line(10, 7, 22, 11, leather_light, 1)
        line(10, 22, 22, 27, outline, 2)
        line(10, 22, 21, 26, gold, 1)
    elif style == "trident":
        # Forked head cover and long leather retention bands.
        body(7, 30, 2, taper=3)
        band(13, 4, gold)
        band(24, 4, steel)
        line(12, 8, 9, 3, outline, 2)
        line(16, 8, 16, 1, outline, 2)
        line(20, 8, 23, 3, outline, 2)
        line(12, 7, 10, 3, gold_light, 1)
        line(20, 7, 22, 3, steel_light, 1)
    elif style == "axe":
        # Head hood with a separate grip loop; the cutting edge remains visible.
        line(8, 5, 23, 5, outline, 2)
        line(8, 5, 12, 16, outline, 2)
        line(12, 16, 23, 19, outline, 2)
        line(23, 19, 27, 8, outline, 2)
        line(10, 6, 13, 14, leather, 2)
        line(13, 15, 22, 17, leather_light, 2)
        line(24, 8, 22, 17, steel, 1)
        line(15, 17, 16, 30, outline, 2)
        line(15, 18, 16, 29, leather, 1)
        band(21, 4, gold)
        band(27, 3, steel)
    elif style == "bow":
        # Wide bow sling: curved limb guards, bridge strap and string channel.
        line(11, 3, 16, 2, outline, 2)
        line(16, 2, 22, 5, outline, 2)
        line(22, 5, 25, 13, outline, 2)
        line(25, 13, 22, 21, outline, 2)
        line(22, 21, 16, 29, outline, 2)
        line(11, 3, 8, 11, outline, 2)
        line(8, 11, 9, 20, outline, 2)
        line(9, 20, 16, 29, outline, 2)
        line(16, 3, 16, 28, steel_light, 1)
        line(8, 11, 24, 21, leather, 2)
        line(9, 11, 23, 20, gold, 1)
        band(15, 7, steel)
    else:
        body(5, 29, 3, taper=5)
        band(6, 5, gold)
        band(11, 4, steel)
        band(25, 4, gold)

    # Common crafted finish: saddle stitches, rivets and a compact compass crest.
    scale = 2
    detailed = [[canvas[y // scale][x // scale] for x in range(64)] for y in range(64)]

    def detail_put(x, y, color):
        if 0 <= x < 64 and 0 <= y < 64 and detailed[y][x][3] > 0:
            detailed[y][x] = (*color, 255)

    stitch = (210, 165, 88)
    stitch_shadow = (74, 42, 28)
    grain = (154, 96, 55)
    glint = (188, 132, 82)
    for y in range(14, 58, 5):
        for x in (23, 40):
            detail_put(x, y, stitch)
            detail_put(x + 1, y + 1, stitch_shadow)
    for y in range(21, 54, 7):
        detail_put(29, y, grain)
        detail_put(35, y + 2, glint)
    for x, y in ((32, 29), (31, 30), (33, 30), (32, 31),
                 (32, 32), (31, 33), (33, 33), (32, 34)):
        detail_put(x, y, gold_light)
    for x, y in ((25, 17), (38, 17), (25, 45), (38, 45)):
        detail_put(x, y, steel_light)
    # Style-specific fine trim avoids making every scabbard look like a recolour.
    if style in {"katana", "greatsword"}:
        for y in range(22, 48, 4):
            detail_put(31 + (2 if style == "katana" else 0), y, gold_light)
    elif style in {"polearm", "trident"}:
        for y in (12, 28, 44, 56):
            for x in range(27, 38, 3):
                detail_put(x, y, gold_light)
    elif style == "bow":
        for x, y in ((21, 13), (25, 18), (29, 23), (33, 28), (37, 33), (41, 38)):
            detail_put(x, y, gold_light)
    return detailed

def mix(color, other, factor):
    return tuple(round(color[i] * (1-factor) + other[i] * factor) for i in range(3))

def rgba_icon(weapon_id, archetype, index):
    """Create detailed Epic Fight-inspired pixel-art equipment sprites."""
    digest = hashlib.sha256(weapon_id.encode("utf-8")).digest()
    hue = int.from_bytes(digest[:2], "big") / 65535.0
    deity_id = weapon_id.removesuffix("_divine_weapon")
    pantheon = DEITY_PANTHEONS[deity_id]
    palette = PANTHEON_ART_PALETTES[pantheon]
    personal_tint = tuple(round(v * 255) for v in colorsys.hsv_to_rgb(hue, 0.72, 0.96))
    base = mix(palette["base"], personal_tint, 0.16)
    accent = mix(palette["accent"], personal_tint, 0.20)
    dark = (19, 20, 29)
    outline = (9, 11, 18)
    steel_shadow = (63, 76, 96)
    steel = (143, 161, 181)
    steel_light = (214, 226, 235)
    steel_glint = (250, 248, 224)
    gold = palette["gold"]
    gold_light = mix(gold, (255, 238, 183), 0.52)
    grip_dark = mix(base, dark, 0.66)
    grip_light = mix(base, (230, 205, 157), 0.34)

    canvas = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]

    def pixel(x, y, color):
        # Preserve the full weapon length and the original pommel anchor.
        # Proportions are refined directly in the blade, guard and grip shapes.
        if 0 <= x < 32 and 0 <= y < 32:
            canvas[y][x] = (*color, 255)

    def rect(x, y, w, h, color):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                pixel(xx, yy, color)

    def line(x0, y0, x1, y1, color, width=1):
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx + dy
        while True:
            for yy in range(y0 - width + 1, y0 + width):
                for xx in range(x0 - width + 1, x0 + width):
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

    def polygon(points, color):
        min_y = max(0, min(p[1] for p in points))
        max_y = min(31, max(p[1] for p in points))
        for y in range(min_y, max_y + 1):
            intersections = []
            for i, (x1, y1) in enumerate(points):
                x2, y2 = points[(i + 1) % len(points)]
                if y1 == y2:
                    continue
                if min(y1, y2) <= y < max(y1, y2):
                    intersections.append(x1 + (y - y1) * (x2 - x1) / (y2 - y1))
            intersections.sort()
            for i in range(0, len(intersections) - 1, 2):
                left = int(round(intersections[i]))
                right = int(round(intersections[i + 1]))
                for x in range(left, right + 1):
                    pixel(x, y, color)

    def outlined_polygon(points, fill, edge=outline):
        polygon(points, fill)
        for i, (x1, y1) in enumerate(points):
            x2, y2 = points[(i + 1) % len(points)]
            line(x1, y1, x2, y2, edge)

    def gem(cx, cy, color):
        points = [(cx, cy - 3), (cx + 3, cy), (cx, cy + 3), (cx - 3, cy)]
        outlined_polygon(points, dark)
        polygon([(cx, cy - 2), (cx + 2, cy), (cx, cy + 2), (cx - 2, cy)], color)
        pixel(cx - 1, cy - 1, steel_glint)
        pixel(cx, cy, steel_light)

    def grip(handle_top, handle_bottom, width=1):
        left = 16 - width // 2
        rect(left - 1, handle_top, width + 2, handle_bottom - handle_top, outline)
        rect(left, handle_top, width, handle_bottom - handle_top, grip_dark)
        line(left, handle_top + 1, left, handle_bottom - 1, grip_light)
        # Alternating leather wrap, kept one pixel wide for Minecraft-scale readability.
        for y in range(handle_top + 1, handle_bottom - 1, 3):
            line(left, y, left + width - 1, min(y + 1, handle_bottom - 2), accent, 1)
        rect(15, handle_bottom - 1, 3, 2, gold)
        pixel(15, handle_bottom, gold_light)
        pixel(16, handle_bottom, steel_glint)

    def blade_sword(kind):
        # Push the crossguard lower and lengthen the blade toward the tip.
        # The grip is repositioned as a real handle, not merely scaled with the blade.
        if kind == "GREATSWORD":
            blade = [(14, 24), (12, 14), (13, 6), (16, 0), (19, 6), (20, 14), (18, 24)]
        elif kind in {"UCHIGATANA", "TACHI"}:
            blade = [(15, 24), (12, 15), (13, 8), (16, 0), (19, 7), (19, 14), (17, 24)]
        elif kind == "DAGGER":
            blade = [(15, 24), (13, 14), (15, 4), (18, 13), (17, 24)]
        else:
            blade = [(14, 24), (12, 14), (13, 6), (16, 0), (19, 6), (20, 14), (18, 24)]

        outlined_polygon(blade, steel_shadow)
        if kind in {"UCHIGATANA", "TACHI"}:
            polygon([(15, 22), (13, 15), (14, 8), (16, 2), (18, 9), (17, 16), (16, 23)], steel)
            line(15, 21, 14, 9, steel_light)
            line(16, 7, 16, 2, steel_glint)
            line(17, 10, 16, 20, steel_shadow)
        elif kind == "DAGGER":
            polygon([(15, 22), (14, 14), (15, 6), (16, 5), (17, 14), (17, 22)], steel)
            line(15, 21, 15, 8, steel_light)
            line(16, 6, 16, 4, steel_glint)
            line(17, 10, 17, 20, steel_shadow)
        else:
            polygon([(15, 23), (14, 14), (15, 7), (16, 2), (17, 7), (18, 14), (17, 23)], steel)
            line(15, 22, 14, 8, steel_light)
            line(16, 6, 16, 1, steel_glint)
            line(17, 8, 18, 17, steel_shadow)
            if kind == "GREATSWORD":
                line(16, 9, 16, 21, steel_light)
        pixel(16, 12, accent)
        pixel(16, 13, gold_light)

        if kind in {"UCHIGATANA", "TACHI"}:
            outlined_polygon([(12, 23), (14, 22), (18, 22), (20, 23),
                              (18, 25), (14, 25)], gold)
            line(14, 23, 18, 23, gold_light)
            grip(25, 31, 2)
            gem(16, 23, accent)
        elif kind == "GREATSWORD":
            outlined_polygon([(10, 24), (13, 22), (19, 22), (22, 24),
                              (20, 26), (12, 26)], gold)
            line(13, 24, 19, 24, gold_light)
            grip(26, 31, 3)
            gem(16, 24, accent)
        elif kind == "DAGGER":
            outlined_polygon([(13, 24), (14, 23), (18, 23), (19, 24),
                              (18, 26), (14, 26)], gold)
            grip(27, 31, 1)
            gem(16, 24, accent)
        else:
            outlined_polygon([(11, 24), (14, 22), (18, 22), (21, 24),
                              (19, 26), (13, 26)], gold)
            line(14, 24, 18, 24, gold_light)
            grip(26, 31, 2)
            gem(16, 24, accent)

    if archetype in {"SWORD", "LONGSWORD", "UCHIGATANA", "TACHI", "GREATSWORD", "DAGGER"}:
        blade_sword(archetype)
    elif archetype == "SCYTHE":
        # Dark haft with a steel crescent blade and a glowing socket.
        line(17, 31, 17, 8, outline, 2)
        line(17, 30, 17, 9, grip_dark, 1)
        line(17, 28, 17, 11, gold, 1)
        crescent = [(16, 9), (19, 4), (24, 0), (29, 1), (27, 6),
                    (23, 8), (20, 12), (17, 14)]
        outlined_polygon(crescent, steel_shadow)
        polygon([(18, 9), (21, 5), (25, 3), (28, 4),
                 (25, 6), (22, 7), (19, 11)], steel_light)
        line(22, 5, 27, 4, steel_glint)
        gem(17, 12, accent)
        rect(14, 25, 6, 2, gold)
        pixel(16, 26, gold_light)
    elif archetype in {"SPEAR", "STAFF", "TRIDENT"}:
        line(16, 31, 16, 6, outline, 2)
        line(16, 30, 16, 7, grip_dark, 1)
        line(16, 28, 16, 8, gold, 1)
        if archetype == "STAFF":
            outlined_polygon([(12, 8), (12, 4), (16, 0), (20, 4), (20, 8),
                              (18, 11), (14, 11)], gold)
            polygon([(14, 6), (16, 3), (18, 6), (16, 9)], accent)
            gem(16, 6, accent)
            pixel(16, 1, steel_glint)
        elif archetype == "TRIDENT":
            outlined_polygon([(13, 8), (10, 2), (13, 1), (16, 5),
                              (19, 0), (22, 1), (19, 8), (18, 11),
                              (14, 11)], gold)
            line(11, 3, 14, 8, steel_light)
            line(16, 4, 16, 9, steel_glint)
            line(21, 3, 18, 8, steel_light)
            gem(16, 10, accent)
        else:
            outlined_polygon([(15, 10), (12, 5), (16, 0), (20, 5), (17, 10)], steel_shadow)
            polygon([(15, 7), (16, 2), (18, 6), (17, 9)], steel_light)
            line(16, 2, 16, 8, steel_glint)
            gem(16, 11, accent)
        # Shaft bands and pommel.
        rect(13, 18, 6, 1, gold)
        rect(14, 27, 4, 2, gold)
        pixel(15, 27, gold_light)
    elif archetype == "AXE":
        line(16, 30, 16, 7, outline, 2)
        line(16, 29, 16, 8, grip_dark, 1)
        for y in range(12, 27, 4):
            line(14, y, 17, y + 1, accent, 1)
        axe_head = [(16, 8), (19, 3), (24, 1), (27, 6), (26, 13),
                    (22, 15), (18, 12), (16, 12)]
        outlined_polygon(axe_head, steel_shadow)
        polygon([(18, 8), (21, 5), (25, 6), (24, 11),
                 (22, 13), (18, 11)], steel)
        line(21, 6, 25, 7, steel_glint)
        line(25, 8, 24, 12, steel_light)
        outlined_polygon([(12, 7), (15, 6), (17, 9), (16, 13),
                          (13, 12)], gold)
        gem(17, 10, accent)
        rect(13, 28, 6, 2, gold)
    elif archetype == "BOW":
        # Pixel-art recurved bow with a taut string, grip, and metal tips.
        line(16, 1, 16, 31, steel_glint)
        line(16, 1, 22, 5, outline, 2)
        line(22, 7, 25, 13, base, 2)
        line(25, 13, 23, 20, base, 2)
        line(23, 20, 17, 28, outline, 2)
        line(16, 1, 11, 6, outline, 2)
        line(11, 8, 8, 14, base, 2)
        line(8, 14, 10, 21, base, 2)
        line(10, 21, 16, 28, outline, 2)
        line(16, 2, 16, 30, steel_light)
        line(16, 14, 21, 16, gold, 2)
        rect(14, 14, 4, 5, grip_dark)
        gem(16, 16, accent)
        pixel(22, 7, gold_light)
        pixel(10, 8, gold_light)

    # Every weapon receives a small heraldic mark near the grip, not a generic
    # large stripe across the blade. This keeps silhouettes clean at 32x32.
    if archetype not in {"UCHIGATANA", "TACHI", "GREATSWORD", "DAGGER",
                         "SCYTHE", "SPEAR", "STAFF", "TRIDENT", "AXE", "BOW"}:
        gem(16, 17, accent)

    finished = finish_icon(canvas, weapon_id, archetype, index, base, accent)
    return fit_weapon_art_to_real_dimensions(finished, archetype)

def finish_icon(source, weapon_id, archetype, index, base, accent):
    """Upscale the silhouette and add crisp 64px material, engraving and rune detail."""
    source_size = len(source)
    scale = 2
    size = source_size * scale
    canvas = [
        [source[y // scale][x // scale] for x in range(size)]
        for y in range(size)
    ]

    digest = hashlib.sha256((weapon_id + ":sigil").encode("utf-8")).digest()
    outline = (20, 22, 30)
    steel_shadow = (55, 69, 86)
    steel_mid = (128, 149, 169)
    steel_light = (218, 231, 240)
    steel_glint = (255, 253, 235)
    gold_mid = (185, 126, 43)
    gold_glint = (255, 224, 142)
    rune_color = mix(accent, steel_light, 0.22)
    rune_shadow = mix(accent, outline, 0.45)
    leather_shadow = mix(base, outline, 0.62)
    leather_mid = mix(base, (160, 112, 69), 0.28)
    leather_glint = mix(base, (245, 215, 165), 0.48)

    def opaque(x, y):
        return 0 <= x < size and 0 <= y < size and canvas[y][x][3] > 0

    def put(x, y, color):
        if opaque(x, y):
            canvas[y][x] = (*color, 255)

    def stroke(points, color):
        for (x1, y1), (x2, y2) in zip(points, points[1:]):
            dx, dy = abs(x2 - x1), -abs(y2 - y1)
            sx = 1 if x1 < x2 else -1
            sy = 1 if y1 < y2 else -1
            err = dx + dy
            while True:
                put(x1, y1, color)
                if x1 == x2 and y1 == y2:
                    break
                error2 = 2 * err
                if error2 >= dy:
                    err += dy
                    x1 += sx
                if error2 <= dx:
                    err += dx
                    y1 += sy

    # Refine the cutting edge and bevel inside the newly revised silhouette.
    # The base sprite now has a longer blade and a lower, more ergonomic hilt.
    if archetype in {"SWORD", "GREATSWORD", "LONGSWORD", "UCHIGATANA", "TACHI", "DAGGER"}:
        for y in range(2, 50):
            row = [x for x in range(25, 40) if opaque(x, y)]
            if not row:
                continue
            left, right = min(row), max(row)
            put(left + 1, y, steel_glint if y % 4 else steel_light)
            if right - left >= 3:
                put(right - 1, y, steel_shadow)
            if 12 <= y <= 35 and opaque(32, y) and y % 3 != 0:
                put(32, y, steel_mid)
        # Recessed central fuller and short bevel glints, leaving room for the rune.
        stroke([(31, 12), (31, 28)], steel_light)
        stroke([(33, 39), (34, 47)], steel_glint)

    elif archetype in {"SPEAR", "TRIDENT", "STAFF"}:
        # Bright forged edges and a narrow central ridge on the head.
        head_end = 24 if archetype != "STAFF" else 22
        for y in range(3, head_end):
            row = [x for x in range(20, 45) if opaque(x, y)]
            if row:
                left, right = min(row), max(row)
                put(left + 1, y, steel_glint if y % 3 else steel_light)
                put(right - 1, y, steel_shadow)
        if archetype != "STAFF":
            stroke([(32, 7), (32, 17)], steel_glint)
        else:
            # A fine halo makes the staff's focus read as a mounted crystal.
            for x, y in ((29, 8), (35, 8), (28, 12), (36, 12), (29, 16), (35, 16)):
                put(x, y, gold_glint)

    elif archetype == "SCYTHE":
        # Sharpen the inside crescent, with a bright edge and a darker forged spine.
        stroke([(37, 22), (42, 17), (49, 12), (54, 10)], steel_glint)
        stroke([(39, 24), (45, 20), (50, 16)], steel_mid)
        for x, y in ((40, 12), (44, 9), (49, 8), (53, 10)):
            put(x, y, steel_light)

    elif archetype == "AXE":
        # Give the axe bit a polished cutting bevel and a darker forged poll.
        stroke([(47, 11), (51, 14), (50, 21), (46, 26)], steel_glint)
        stroke([(42, 12), (45, 15), (44, 22)], steel_mid)
        for x, y in ((39, 9), (42, 8), (45, 9)):
            put(x, y, gold_glint)

    elif archetype == "BOW":
        # Accentuate the recurved limbs and reinforce the grip and nocking point.
        stroke([(22, 13), (28, 18), (30, 26)], leather_glint)
        stroke([(42, 14), (36, 19), (34, 25)], leather_glint)
        put(32, 31, gold_glint)
        put(33, 32, steel_glint)

    # Deity-specific 3x5 maker's rune. Each weapon receives a deterministic glyph
    # instead of a repeated decorative stripe; it is subtle and inset into the art.
    rune_bits = int.from_bytes(digest[2:4], "big")
    # Encode the deity hash directly into a 3x5 maker's mark. This gives every
    # weapon its own stable glyph, rather than choosing from a handful of symbols.
    pattern = [
        (bit % 3, bit // 3)
        for bit in range(15)
        if rune_bits & (1 << bit)
    ]
    rune_x = 30
    rune_y = 23 if archetype in {"SWORD", "GREATSWORD", "LONGSWORD",
                                  "UCHIGATANA", "TACHI", "DAGGER"} else 12
    if archetype == "SCYTHE":
        rune_x, rune_y = 41, 15
    elif archetype == "AXE":
        rune_x, rune_y = 43, 16
    elif archetype == "BOW":
        rune_x, rune_y = 30, 30
    elif archetype == "STAFF":
        rune_x, rune_y = 30, 18
    for dx, dy in pattern:
        x, y = rune_x + dx, rune_y + dy
        if opaque(x, y):
            put(x, y, rune_color)
            if opaque(x + 1, y + 1) and (dx + dy) % 2 == 0:
                put(x + 1, y + 1, rune_shadow)

    # Higher-resolution leather grain and hand-wrapped binding on the grip.
    for y in range(50, 64):
        grip_row = [x for x in range(27, 38) if opaque(x, y)]
        if not grip_row:
            continue
        left, right = min(grip_row), max(grip_row)
        if y % 4 == 0:
            put((left + right) // 2, y, leather_glint)
        elif y % 4 == 2:
            put((left + right) // 2, y, leather_shadow)
        if y % 6 == 0:
            put(left, y, gold_mid)
            put(right, y, gold_glint)

    # Small specular facets on divine stones and gold fittings.
    for y in range(size):
        for x in range(size):
            r, g, b, a = canvas[y][x]
            if a and (r, g, b) == accent:
                put(x - 1, y - 1, steel_glint)
                put(x + 1, y + 1, rune_shadow)

    # Directional edge lighting: a restrained upper-left rim and a dark lower-right
    # bevel make the sprite read as forged metal instead of a flat coloured cutout.
    original = [row[:] for row in canvas]
    for y in range(size):
        for x in range(size):
            r, g, b, a = original[y][x]
            if not a:
                continue
            exposed = (
                not (0 <= x - 1 < size and original[y][x - 1][3]) or
                not (0 <= y - 1 < size and original[y - 1][x][3])
            )
            shadow_edge = (
                not (0 <= x + 1 < size and original[y][x + 1][3]) or
                not (0 <= y + 1 < size and original[y + 1][x][3])
            )
            luminance = (r * 3 + g * 6 + b) // 10
            if exposed and luminance > 48:
                put(x, y, mix((r, g, b), steel_light, 0.24))
            elif shadow_edge and luminance > 48:
                put(x, y, mix((r, g, b), outline, 0.22))

    # Fine engraved maker-lines sit inside the blade face. Their geometry is
    # derived from the deity hash, so each patron gets a stable, distinct etching.
    if archetype in {"SWORD", "GREATSWORD", "LONGSWORD", "UCHIGATANA", "TACHI", "DAGGER"}:
        etch_seed = int.from_bytes(digest[4:6], "big")
        etch_y = 25 + (etch_seed % 5)
        etch_len = 4 + ((etch_seed >> 3) % 4)
        etch_color = mix(accent, steel_light, 0.58)
        for offset in range(etch_len):
            yy = etch_y + offset * 2
            xx = 30 + ((etch_seed >> (offset % 8)) & 1)
            if opaque(xx, yy):
                put(xx, yy, etch_color)
            if offset % 2 == 0 and opaque(xx + 1, yy):
                put(xx + 1, yy, rune_shadow)

    # Reinforce gem facets with a bright crown and a shaded lower point. This
    # only touches pixels already carrying the patron accent, preserving the
    # transparent silhouette and the original item dimensions.
    for y in range(1, size - 1):
        for x in range(1, size - 1):
            if not opaque(x, y):
                continue
            if canvas[y][x][:3] == accent:
                if opaque(x - 1, y - 1):
                    put(x - 1, y - 1, steel_glint)
                if opaque(x + 1, y + 1):
                    put(x + 1, y + 1, rune_shadow)

    # The hilt gets its own finish pass: braided leather, tiny brass rivets,
    # and a polished pommel cap. The strokes remain clipped to the silhouette.
    grip_rows = []
    for y in range(50, 64):
        xs = [x for x in range(22, 43) if opaque(x, y)]
        if xs:
            grip_rows.append((y, min(xs), max(xs)))
    for y, left, right in grip_rows:
        width = right - left + 1
        if width >= 3 and y + 3 < size:
            stroke([(left + 1, y), (right - 1, y + 3)], leather_glint)
            stroke([(right - 1, y), (left + 1, y + 3)], leather_shadow)
        elif width == 2 and y % 3 == 0:
            put(left, y, leather_glint)
            put(right, y, rune_shadow)
        if y % 5 == 0:
            put(left, y, gold_mid)
            put(right, y, gold_glint)

    # Decorative guard engraving is unique per item but follows the same
    # restrained metalwork language across swords, katana, axes and daggers.
    if archetype in {"SWORD", "GREATSWORD", "LONGSWORD", "UCHIGATANA", "TACHI", "DAGGER"}:
        guard_rows = []
        for y in range(43, 54):
            xs = [x for x in range(18, 46) if opaque(x, y)]
            if xs:
                guard_rows.append((y, min(xs), max(xs)))
        for index_guard, (y, left, right) in enumerate(guard_rows):
            if index_guard % 2 == 0 and right - left >= 5:
                center = (left + right) // 2
                put(center, y, gold_glint)
                if opaque(center - 2, y):
                    put(center - 2, y, gold_mid)
                if opaque(center + 2, y):
                    put(center + 2, y, gold_mid)

    # Reinforce collars on long weapons and make each shaft visibly segmented.
    if archetype in {"SPEAR", "STAFF", "TRIDENT", "SCYTHE", "AXE"}:
        for y in (35, 45, 55):
            xs = [x for x in range(25, 40) if opaque(x, y)]
            if xs:
                left, right = min(xs), max(xs)
                for x in range(left, right + 1):
                    if (x + y) % 2 == 0:
                        put(x, y, gold_glint if x == left or x == right else gold_mid)

    # Bows receive fine limb inlays and a highlighted nocking point; the string
    # stays a distinct bright line and is not buried under the wood texture.
    if archetype == "BOW":
        for y in range(16, 48, 7):
            for x in (23, 24, 39, 40):
                if opaque(x, y):
                    put(x, y, gold_glint)
        for x, y in ((31, 28), (32, 29), (33, 30), (32, 31)):
            if opaque(x, y):
                put(x, y, steel_glint)

    # Pantheon-specific heraldic marks make the 65 sprites feel like a cohesive
    # armory collection rather than one generic weapon recoloured 65 times.
    pantheon = DEITY_PANTHEONS[weapon_id.removesuffix("_divine_weapon")]
    pantheon_marks = {
        "GREEK": [(-2, 0), (-1, -1), (0, -2), (1, -1), (2, 0),
                  (-1, 1), (0, 2), (1, 1)],
        "NORSE": [(-2, -2), (0, 0), (2, 2), (2, -2), (0, 0), (-2, 2),
                  (0, -2), (0, 2)],
        "EGYPTIAN": [(0, -3), (-1, -2), (1, -2), (-2, 0), (2, 0),
                     (-1, 2), (0, 3), (1, 2)],
        "JAPANESE": [(-3, 1), (-2, 0), (-1, 1), (0, 2), (1, 1),
                     (2, 0), (3, 1), (0, -2)],
        "SLAVIC": [(-2, 0), (-1, -1), (0, -2), (1, -1), (2, 0),
                   (1, 1), (0, 2), (-1, 1)],
        "CELTIC": [(-2, -1), (-1, -2), (0, -1), (1, -2), (2, -1),
                   (2, 1), (1, 2), (0, 1), (-1, 2), (-2, 1)],
        "CHINESE": [(-3, 0), (-2, -1), (-1, 0), (0, -1), (1, 0),
                    (2, -1), (3, 0), (1, 2), (0, 1), (-1, 2)],
        "HINDU": [(0, -3), (-1, -2), (0, -1), (1, -2), (-2, 0),
                  (0, 0), (2, 0), (-1, 2), (0, 3), (1, 2)],
        "AZTEC": [(-2, -2), (0, -2), (2, -2), (-1, -1), (1, -1),
                  (-2, 0), (0, 0), (2, 0), (-1, 1), (1, 1), (0, 2)],
        "MESOPOTAMIAN": [(-3, 2), (-2, 1), (-1, 0), (0, -1),
                         (1, 0), (2, 1), (3, 2), (-1, 2), (0, 1), (1, 2)],
        "POLYNESIAN": [(-3, -1), (-2, 0), (-1, 1), (0, 2),
                       (1, 1), (2, 0), (3, -1), (-1, -2), (1, -2)],
    }
    if archetype in {"SWORD", "GREATSWORD", "LONGSWORD", "UCHIGATANA", "TACHI", "DAGGER"}:
        mark_x, mark_y = 32, 47
    elif archetype in {"SPEAR", "STAFF", "TRIDENT"}:
        mark_x, mark_y = 32, 24
    elif archetype == "SCYTHE":
        mark_x, mark_y = 43, 26
    elif archetype == "AXE":
        mark_x, mark_y = 43, 25
    else:
        mark_x, mark_y = 32, 34
    mark = pantheon_marks[pantheon]
    for index_mark, (dx, dy) in enumerate(mark):
        px, py = mark_x + dx, mark_y + dy
        put(px, py, gold_glint if index_mark % 3 == 0 else rune_color)
        if index_mark % 2 == 0 and opaque(px + 1, py):
            put(px + 1, py, rune_shadow)

    return canvas

def weapon_display_scale(archetype):
    display = EPICFIGHT_ITEM_DISPLAY.get(
        archetype,
        EPICFIGHT_ITEM_DISPLAY["SPEAR"] if archetype in {"STAFF", "SCYTHE", "TRIDENT"}
        else VANILLA_HANDHELD_DISPLAY
    )
    return float(display["thirdperson_righthand"]["scale"][0])

def fit_weapon_art_to_real_dimensions(source, archetype):
    """Fit the visible 2D silhouette to its real-world size while retaining the hand/grip anchor."""
    profile = REAL_WEAPON_DIMENSIONS[archetype]
    if profile["visual_mode"] == "none":
        return source

    height = len(source)
    width = len(source[0])
    opaque = [
        (x, y)
        for y, row in enumerate(source)
        for x, pixel in enumerate(row)
        if pixel[3] > 0
    ]
    if not opaque:
        raise SystemExit(f"{archetype} generated an empty weapon sprite")

    min_x = min(x for x, _ in opaque)
    max_x = max(x for x, _ in opaque)
    min_y = min(y for _, y in opaque)
    max_y = max(y for _, y in opaque)
    scale = weapon_display_scale(archetype)

    target_width_px = profile["visual_width_m"] * width / scale
    current_width_px = max_x - min_x + 1
    # Keep a readable minimum for the 64px pixel-art texture; the in-game
    # silhouette is still materially slimmer than the earlier full-width sprite.
    width_factor = max(0.28, min(1.0, target_width_px / current_width_px))
    center_x = (min_x + max_x) / 2.0

    mode = profile["visual_mode"]
    if mode == "blade":
        anchor_y = profile["anchor_y"] * 2
        fixed_lower_span = max_y - anchor_y + 1
        desired_span_px = profile["overall_m"] * height / scale
        upper_span = anchor_y - min_y + 1
        desired_upper_span = max(2.0, desired_span_px - fixed_lower_span)
        upper_factor = min(1.0, desired_upper_span / upper_span)

        def map_y(y):
            if y < anchor_y:
                return anchor_y - round((anchor_y - y) * upper_factor)
            return y
    else:
        anchor_y = profile["anchor_y"] * 2
        current_span_px = max_y - min_y + 1
        desired_span_px = profile["overall_m"] * height / scale
        length_factor = min(1.0, desired_span_px / current_span_px)

        def map_y(y):
            return round(anchor_y + (y - anchor_y) * length_factor)

    fitted = [[(0, 0, 0, 0) for _ in range(width)] for _ in range(height)]
    for y, row in enumerate(source):
        mapped_y = map_y(y)
        if not 0 <= mapped_y < height:
            continue
        for x, pixel in enumerate(row):
            if pixel[3] == 0:
                continue
            mapped_x = round(center_x + (x - center_x) * width_factor)
            if 0 <= mapped_x < width:
                fitted[mapped_y][mapped_x] = pixel

    fitted_pixels = [
        (x, y)
        for y, row in enumerate(fitted)
        for x, pixel in enumerate(row)
        if pixel[3] > 0
    ]
    if not fitted_pixels:
        raise SystemExit(f"{archetype} dimension fitting removed the entire weapon sprite")
    fitted_span = max(y for _, y in fitted_pixels) - min(y for _, y in fitted_pixels) + 1
    fitted_width = max(x for x, _ in fitted_pixels) - min(x for x, _ in fitted_pixels) + 1
    target_height = round(profile["overall_m"] * height / scale)
    if abs(fitted_span - target_height) > max(3, round(target_height * 0.18)):
        raise SystemExit(
            f"{archetype} visual length is outside tolerance: {fitted_span}px vs {target_height}px target"
        )
    if fitted_width < 2:
        raise SystemExit(f"{archetype} visual width collapsed below 2 pixels")
    return fitted

# The revised Epic Fight display transforms are calibrated per archetype around
# the newly moved grip anchors; do not blanket-scale translations across item types.

# Native Epic Fight sound events: sharp blade swishes, heavier sweeps and
# distinct blade/blunt impact feedback. These only load with Epic Fight installed.
WEAPON_SOUND_PROFILES = {
    "SWORD": {
        "swing_sound": "epicfight:entity.weapon.whoosh_sharp",
        "hit_sound": "epicfight:entity.hit.blade",
    },
    "GREATSWORD": {
        "swing_sound": "epicfight:entity.weapon.whoosh_hard",
        "hit_sound": "epicfight:entity.hit.blade",
    },
    "LONGSWORD": {
        "swing_sound": "epicfight:entity.weapon.whoosh_sharp",
        "hit_sound": "epicfight:entity.hit.blade",
    },
    "UCHIGATANA": {
        "swing_sound": "epicfight:entity.weapon.whoosh_sharp",
        "hit_sound": "epicfight:entity.hit.blade",
    },
    "TACHI": {
        "swing_sound": "epicfight:entity.weapon.whoosh_sharp",
        "hit_sound": "epicfight:entity.hit.blade",
    },
    "SPEAR": {
        "swing_sound": "epicfight:entity.weapon.whoosh_rod",
        "hit_sound": "epicfight:entity.hit.blade",
    },
    "STAFF": {
        "swing_sound": "epicfight:entity.weapon.whoosh_rod",
        "hit_sound": "epicfight:entity.hit.blunt",
    },
    "DAGGER": {
        "swing_sound": "epicfight:entity.weapon.whoosh_small",
        "hit_sound": "epicfight:entity.hit.blade",
    },
    "SCYTHE": {
        "swing_sound": "epicfight:entity.weapon.whoosh_sharp",
        "hit_sound": "epicfight:entity.hit.blade",
    },
    "AXE": {
        "swing_sound": "epicfight:entity.weapon.whoosh_hard",
        "hit_sound": "epicfight:entity.hit.blade",
    },
}

# Per-archetype combat metadata shared by item capabilities and Epic Fight.
# Reach values are additive Forge entity-reach bonuses, in blocks.
ARMOR_NEGATION_PROFILES = {
    "SWORD": 8.0, "GREATSWORD": 16.0, "LONGSWORD": 12.0,
    "UCHIGATANA": 10.0, "TACHI": 12.0, "SPEAR": 9.0,
    "STAFF": 4.0, "DAGGER": 5.0, "SCYTHE": 14.0,
    "AXE": 15.0, "BOW": 2.0, "TRIDENT": 11.0,
}
REACH_PROFILES = {
    "SWORD": 0.10, "GREATSWORD": 0.20, "LONGSWORD": 0.18,
    "UCHIGATANA": 0.12, "TACHI": 0.18, "SPEAR": 0.50,
    "STAFF": 0.35, "DAGGER": 0.02, "SCYTHE": 0.48,
    "AXE": 0.12, "BOW": 0.0, "TRIDENT": 0.38,
}

# Epic Fight item-skin trails are keyed by the exact item registry ID. The
# endpoint lengths follow the stock 1.20.1 sword, dagger, longsword and spear
# trail conventions so effects line up with the 2D sprite's cutting edge.
WEAPON_TRAIL_PROFILES = {
    "SWORD":       ([0.0, 0.10, -0.06], [0.0, -0.05, -0.72], 4, 5),
    "GREATSWORD":  ([0.0, 0.00, -0.10], [0.0, -0.18, -1.10], 6, 4),
    "LONGSWORD":   ([0.0, 0.00, -0.08], [0.0,  0.16, -0.88], 5, 5),
    "UCHIGATANA":  ([0.0, 0.10, -0.08], [0.0,  0.16, -0.80], 5, 5),
    "TACHI":       ([0.0, 0.10, -0.10], [0.0,  0.15, -0.95], 5, 5),
    "SPEAR":       ([0.0, 0.20, -0.10], [0.0,  0.20, -1.05], 6, 4),
    "STAFF":       ([0.0, 0.10, -0.08], [0.0,  0.15, -0.85], 5, 4),
    "DAGGER":      ([0.0, 0.00, -0.03], [0.0,  0.05, -0.30], 3, 5),
    "SCYTHE":      ([0.0, 0.25, -0.10], [0.0,  0.45, -1.05], 6, 5),
    "AXE":         ([0.0, 0.05, -0.05], [0.0, -0.16, -0.58], 5, 4),
    "TRIDENT":     ([0.0, 0.20, -0.08], [0.0,  0.20, -0.95], 6, 4),
}

def deity_trail_color(weapon_id):
    digest = hashlib.sha256(weapon_id.encode("utf-8")).digest()
    hue = int.from_bytes(digest[:2], "big") / 65535.0
    return [round(channel * 255) for channel in colorsys.hsv_to_rgb(hue, 0.72, 0.96)]

def weapon_item_skin(weapon_id, archetype):
    skin = {}
    if archetype == "BOW":
        # DivineBowItem extends BowItem; preserve Epic Fight's two-handed draw pose.
        skin["renderer"] = "ranged"
    elif archetype == "TRIDENT":
        # DivineTridentItem extends TridentItem; preserve Epic Fight's trident pose.
        skin["renderer"] = "trident"

    trail_profile = WEAPON_TRAIL_PROFILES.get(archetype)
    if trail_profile:
        begin_pos, end_pos, lifetime, interpolations = trail_profile
        skin["trail"] = {
            "color": deity_trail_color(weapon_id),
            "begin_pos": begin_pos,
            "end_pos": end_pos,
            "lifetime": lifetime,
            "interpolations": interpolations,
            "texture_path": "epicfight:textures/particle/swing_trail.png",
            "particle_type": "epicfight:swing_trail",
        }
    return skin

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
    capability = {
        "type": ef_type,
        "attributes": {
            "common": {
                "armor_negation": ARMOR_NEGATION_PROFILES[archetype],
                "impact": impact,
                "max_strikes": max_strikes,
                "reach": REACH_PROFILES[archetype],
            }
        }
    }
    collider = weapon_collider(archetype)
    if collider is not None:
        number, size, center = collider
        capability["collider"] = {
            "number": number,
            "size": list(size),
            "center": list(center),
        }
    return capability

def generate_weapon_sheath(assets):
    # The inventory item keeps a clean universal icon, while the player-back
    # renderer selects a silhouette matched to the carried weapon archetype.
    styles = ("sword", "greatsword", "katana", "dagger", "polearm", "trident", "axe", "bow")
    for style in styles:
        sheath_texture = weapon_sheath_icon(style)
        write_png(assets / f"textures/entity/weapon_sheath_{style}.png", sheath_texture)
    default_texture = weapon_sheath_icon("sword")
    write_png(assets / "textures/item/weapon_sheath.png", default_texture)
    write_png(assets / "textures/entity/weapon_sheath.png", default_texture)
    model_file = assets / "models/item/weapon_sheath.json"
    model_file.parent.mkdir(parents=True, exist_ok=True)
    model_file.write_text(json.dumps({
        "parent": "item/generated",
        "textures": {"layer0": "worldsbeyond:item/weapon_sheath"}
    }, indent=2) + "\n", encoding="utf-8")


def main():
    assets = OUT / "assets/worldsbeyond"
    data = OUT / "data/worldsbeyond"
    generate_weapon_sheath(assets)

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

        # Swords and axes must use vanilla handheld positioning; earlier custom
        # offsets borrowed the dagger pose and made the grip sit across the palm.
        if archetype in {"SWORD", "AXE", "BOW"} and item_display != VANILLA_HANDHELD_DISPLAY:
            raise SystemExit(f"{weapon_id} must use the vanilla handheld display profile")
        # Epic Fight-specific archetypes must keep their reference model transforms.
        if archetype in {"DAGGER", "GREATSWORD", "LONGSWORD", "SPEAR", "UCHIGATANA", "TACHI"}:
            if archetype not in EPICFIGHT_ITEM_DISPLAY:
                raise SystemExit(f"{weapon_id} is missing the canonical Epic Fight hand profile")
        if archetype == "LONGSWORD":
            right_hand = item_display["thirdperson_righthand"]
            left_hand = item_display["thirdperson_lefthand"]
            if right_hand["rotation"] != [0, -90, 55] or left_hand["rotation"] != [0, 90, -55]:
                raise SystemExit("LONGSWORD third-person pose must match the supplied 55-degree reference")
            for component in ("translation", "scale"):
                if right_hand[component] != left_hand[component]:
                    raise SystemExit(f"LONGSWORD left/right {component} must stay mirrored and aligned")
        if parent_model not in {"item/generated", "item/bow"}:
            raise SystemExit(f"{weapon_id} must use a flat generated item model")
        model_file = assets / "models/item" / f"{weapon_id}.json"
        model_file.parent.mkdir(parents=True, exist_ok=True)
        model_file.write_text(json.dumps(item_model, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        write_png(assets / "textures/item" / f"{weapon_id}.png", rgba_icon(weapon_id, archetype, index))

        skin_file = assets / "item_skins" / f"{weapon_id}.json"
        skin_file.parent.mkdir(parents=True, exist_ok=True)
        skin_data = weapon_item_skin(weapon_id, archetype)
        skin_file.write_text(json.dumps(skin_data, indent=2) + "\n", encoding="utf-8")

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
        expected_type_collider = weapon_collider(archetype)
        if spec["collider"] != expected_type_collider:
            raise SystemExit(
                f"{archetype} shared weapon type collider is out of sync with its physical dimension profile"
            )
        number, size, center = spec["collider"]
        type_json = {
            "category": spec["category"],
            "collider": {"number": number, "size": list(size), "center": list(center)},
            "usable_in_offhand": spec["style"] == "one_hand",
            "can_lead_from_offhand": False,
            "swing_sound": WEAPON_SOUND_PROFILES[archetype]["swing_sound"],
            "hit_sound": WEAPON_SOUND_PROFILES[archetype]["hit_sound"],
            "hit_particle": "epicfight:hit_blunt" if archetype == "STAFF" else "epicfight:hit_blade",
            "styles": {"default": spec["style"], "cases": []},
            "combos": {spec["style"]: spec["combos"]}
            # Deliberately omit innate_skills: books own techniques and special moves.
        }
        type_file = data / "capabilities/weapons/types" / f"{spec['type'].split(':', 1)[-1]}.json"
        type_file.parent.mkdir(parents=True, exist_ok=True)
        type_file.write_text(json.dumps(type_json, indent=2) + "\n", encoding="utf-8")

    if len(compat_weapons) != 65:
        raise SystemExit(f"Expected 65 CompatLink entries, found {len(compat_weapons)}")

    def png_dimensions(path):
        with path.open("rb") as image_file:
            header = image_file.read(24)
        if len(header) != 24 or header[:8] != b"\x89PNG\r\n\x1a\n" or header[12:16] != b"IHDR":
            raise SystemExit(f"Invalid PNG header: {path}")
        return struct.unpack(">2I", header[16:24])

    generated_texture_paths = [
        assets / "textures/item" / f"{deity_id}_divine_weapon.png"
        for deity_id, _, _ in weapons
    ]
    generated_texture_paths += [
        assets / "textures/item/weapon_sheath.png",
        assets / "textures/entity/weapon_sheath.png",
    ]
    texture_hashes = set()
    for texture_path in generated_texture_paths:
        if png_dimensions(texture_path) != (64, 64):
            raise SystemExit(f"{texture_path.name} must be a 64x64 detailed weapon texture")
        digest = hashlib.sha256(texture_path.read_bytes()).hexdigest()
        if texture_path.name.endswith("_divine_weapon.png") and digest in texture_hashes:
            raise SystemExit(f"Duplicate divine weapon texture detected: {texture_path.name}")
        if texture_path.name.endswith("_divine_weapon.png"):
            texture_hashes.add(digest)

    generated_skins = list((assets / "item_skins").glob("*.json"))
    expected_skin_ids = {f"{deity_id}_divine_weapon" for deity_id, _, _ in weapons}
    actual_skin_ids = {skin_file.stem for skin_file in generated_skins}
    if actual_skin_ids != expected_skin_ids:
        missing = sorted(expected_skin_ids - actual_skin_ids)
        unexpected = sorted(actual_skin_ids - expected_skin_ids)
        raise SystemExit(f"Epic Fight item skins do not match the divine weapon catalog; missing={missing}, unexpected={unexpected}")

    for deity_id, _, archetype in weapons:
        weapon_id = f"{deity_id}_divine_weapon"
        skin_file = assets / "item_skins" / f"{weapon_id}.json"
        skin_data = json.loads(skin_file.read_text(encoding="utf-8"))
        expected_renderer = {"BOW": "ranged", "TRIDENT": "trident"}.get(archetype)
        if expected_renderer and skin_data.get("renderer") != expected_renderer:
            raise SystemExit(f"{weapon_id} must use Epic Fight's {expected_renderer} renderer")
        if archetype in WEAPON_TRAIL_PROFILES and "trail" not in skin_data:
            raise SystemExit(f"{weapon_id} is missing its archetype swing trail")
        if archetype == "BOW" and "trail" in skin_data:
            raise SystemExit(f"{weapon_id} must keep the native ranged render without a melee trail")

        if "trail" in skin_data:
            trail = skin_data["trail"]
            if len(trail.get("begin_pos", [])) != 3 or len(trail.get("end_pos", [])) != 3:
                raise SystemExit(f"Invalid swing-trail endpoints in {skin_file.name}")
            if not all(isinstance(value, (int, float)) for value in trail["begin_pos"] + trail["end_pos"]):
                raise SystemExit(f"Non-numeric swing-trail endpoint in {skin_file.name}")
            if trail.get("particle_type") != "epicfight:swing_trail":
                raise SystemExit(f"Invalid swing-trail particle in {skin_file.name}")
            color = trail.get("color", [])
            if len(color) != 3 or not all(0 <= channel <= 255 for channel in color):
                raise SystemExit(f"Invalid deity trail color in {skin_file.name}")

        capability_file = data / "capabilities/weapons" / f"{weapon_id}.json"
        capability_data = json.loads(capability_file.read_text(encoding="utf-8"))
        common = capability_data.get("attributes", {}).get("common", {})
        for attribute in ("armor_negation", "impact", "max_strikes", "reach"):
            if attribute not in common:
                raise SystemExit(f"{weapon_id} is missing Epic Fight attribute {attribute}")

        expected_collider = weapon_collider(archetype)
        actual_collider = capability_data.get("collider")
        if expected_collider is None:
            if actual_collider is not None:
                raise SystemExit(f"{weapon_id} must not define a melee collider")
        else:
            number, size, center = expected_collider
            expected_json = {"number": number, "size": list(size), "center": list(center)}
            if actual_collider != expected_json:
                raise SystemExit(f"{weapon_id} collider does not match its physical dimension profile")
            trail = skin_data.get("trail")
            if trail and abs(abs(trail["end_pos"][2]) - REAL_WEAPON_DIMENSIONS[archetype]["strike_m"]) > 0.02:
                raise SystemExit(f"{weapon_id} swing trail does not match its physical strike length")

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
