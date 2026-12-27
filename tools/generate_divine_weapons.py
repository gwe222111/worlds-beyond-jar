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
    """Create detailed Epic Fight-inspired pixel-art equipment sprites."""
    digest = hashlib.sha256(weapon_id.encode("utf-8")).digest()
    hue = int.from_bytes(digest[:2], "big") / 65535.0
    base = tuple(round(v * 255) for v in colorsys.hsv_to_rgb(hue, 0.72, 0.86))
    accent_hue = (hue + 0.11 + (index % 5) * 0.018) % 1.0
    accent = tuple(round(v * 255) for v in colorsys.hsv_to_rgb(accent_hue, 0.82, 0.96))
    dark = (19, 20, 29)
    outline = (9, 11, 18)
    steel_shadow = (63, 76, 96)
    steel = (143, 161, 181)
    steel_light = (214, 226, 235)
    steel_glint = (250, 248, 224)
    gold = (202, 151, 59)
    gold_light = (255, 220, 126)
    grip_dark = mix(base, dark, 0.66)
    grip_light = mix(base, (230, 205, 157), 0.34)

    canvas = [[(0, 0, 0, 0) for _ in range(32)] for _ in range(32)]

    def pixel(x, y, color):
        # Compact every silhouette around the pommel/butt end so the hand-grip
        # stays at the same anchor while blades, shafts and handles become shorter.
        x = round(16 + (x - 16) * 0.82)
        y = round(30 + (y - 30) * 0.82)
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

    def grip(handle_top, handle_bottom, width=3):
        left = 16 - width // 2
        rect(left - 1, handle_top, width + 2, handle_bottom - handle_top, outline)
        rect(left, handle_top, width, handle_bottom - handle_top, grip_dark)
        line(left, handle_top + 1, left, handle_bottom - 1, grip_light)
        # Alternating leather wrap, kept one pixel wide for Minecraft-scale readability.
        for y in range(handle_top + 1, handle_bottom - 1, 3):
            line(left, y, left + width - 1, min(y + 1, handle_bottom - 2), accent, 1)
        rect(14, handle_bottom - 1, 5, 2, gold)
        pixel(15, handle_bottom, gold_light)
        pixel(16, handle_bottom, steel_glint)

    def blade_sword(kind):
        if kind == "GREATSWORD":
            blade = [(13, 21), (10, 12), (12, 5), (16, 1), (20, 5), (22, 12), (19, 21)]
            bevel_left, bevel_right = 13, 19
        elif kind in {"UCHIGATANA", "TACHI"}:
            blade = [(14, 21), (11, 14), (12, 8), (16, 2), (19, 7), (19, 13), (18, 21)]
            bevel_left, bevel_right = 14, 18
        elif kind == "DAGGER":
            blade = [(14, 22), (12, 13), (16, 5), (20, 13), (18, 22)]
            bevel_left, bevel_right = 14, 18
        else:
            blade = [(13, 21), (11, 13), (13, 6), (16, 2), (19, 6), (21, 13), (19, 21)]
            bevel_left, bevel_right = 13, 19

        outlined_polygon(blade, steel_shadow)
        # Broad silver face, a dark bevel, a bright cutting edge and a narrow fuller.
        if kind in {"UCHIGATANA", "TACHI"}:
            polygon([(14, 19), (12, 13), (14, 8), (17, 4), (18, 9), (17, 15), (17, 20)], steel)
            line(14, 18, 14, 8, steel_light)
            line(15, 7, 17, 4, steel_glint)
            line(18, 10, 17, 17, steel_shadow)
        else:
            polygon([(14, 20), (12, 13), (14, 7), (16, 3), (18, 7), (20, 13), (18, 20)], steel)
            line(14, 19, 14, 7, steel_light)
            line(15, 6, 16, 3, steel_glint)
            line(18, 8, 19, 14, steel_shadow)
            if kind == "GREATSWORD":
                line(16, 8, 16, 17, steel_light)
        # Small rune/energy inset gives the weapon its patron-specific identity.
        pixel(16, 11, accent)
        pixel(16, 12, gold_light)

        if kind in {"UCHIGATANA", "TACHI"}:
            # Tsuba and ray-skin handle.
            outlined_polygon([(12, 20), (14, 19), (18, 19), (20, 20),
                              (19, 22), (13, 22)], gold)
            line(13, 20, 19, 20, gold_light)
            grip(22, 29, 3)
            gem(16, 20, accent)
        elif kind == "GREATSWORD":
            outlined_polygon([(9, 21), (12, 19), (20, 19), (23, 21),
                              (21, 23), (11, 23)], gold)
            line(11, 21, 21, 21, gold_light)
            grip(23, 29, 4)
            gem(16, 21, accent)
        elif kind == "DAGGER":
            outlined_polygon([(11, 22), (13, 20), (19, 20), (21, 22),
                              (19, 24), (13, 24)], gold)
            grip(24, 29, 3)
            gem(16, 22, accent)
        else:
            outlined_polygon([(10, 21), (13, 19), (19, 19), (22, 21),
                              (20, 23), (12, 23)], gold)
            line(12, 21, 20, 21, gold_light)
            grip(23, 29, 3)
            gem(16, 21, accent)

    if archetype in {"SWORD", "LONGSWORD", "UCHIGATANA", "TACHI", "GREATSWORD", "DAGGER"}:
        blade_sword(archetype)
    elif archetype == "SCYTHE":
        # Dark haft with a steel crescent blade and a glowing socket.
        line(17, 30, 17, 9, outline, 3)
        line(16, 29, 16, 10, grip_dark, 2)
        line(17, 27, 17, 12, gold, 1)
        crescent = [(16, 10), (19, 5), (24, 2), (29, 3), (27, 7),
                    (23, 8), (20, 12), (17, 14)]
        outlined_polygon(crescent, steel_shadow)
        polygon([(18, 9), (21, 5), (25, 3), (28, 4),
                 (25, 6), (22, 7), (19, 11)], steel_light)
        line(22, 5, 27, 4, steel_glint)
        gem(17, 12, accent)
        rect(14, 25, 6, 2, gold)
        pixel(16, 26, gold_light)
    elif archetype in {"SPEAR", "STAFF", "TRIDENT"}:
        line(16, 30, 16, 7, outline, 4 if archetype == "STAFF" else 2)
        line(15, 29, 15, 8, grip_dark, 2)
        line(16, 27, 16, 9, gold, 1)
        if archetype == "STAFF":
            outlined_polygon([(12, 8), (12, 4), (16, 1), (20, 4), (20, 8),
                              (18, 11), (14, 11)], gold)
            polygon([(14, 6), (16, 3), (18, 6), (16, 9)], accent)
            gem(16, 6, accent)
            pixel(16, 1, steel_glint)
        elif archetype == "TRIDENT":
            outlined_polygon([(13, 8), (10, 2), (13, 1), (16, 5),
                              (19, 1), (22, 2), (19, 8), (18, 11),
                              (14, 11)], gold)
            line(11, 3, 14, 8, steel_light)
            line(16, 4, 16, 9, steel_glint)
            line(21, 3, 18, 8, steel_light)
            gem(16, 10, accent)
        else:
            outlined_polygon([(15, 10), (12, 5), (16, 1), (20, 5), (17, 10)], steel_shadow)
            polygon([(15, 7), (16, 2), (18, 6), (17, 9)], steel_light)
            line(16, 2, 16, 8, steel_glint)
            gem(16, 11, accent)
        # Shaft bands and pommel.
        rect(13, 18, 6, 1, gold)
        rect(14, 27, 4, 2, gold)
        pixel(15, 27, gold_light)
    elif archetype == "AXE":
        line(16, 30, 16, 7, outline, 4)
        line(15, 29, 15, 8, grip_dark, 2)
        for y in range(12, 27, 4):
            line(14, y, 17, y + 1, accent, 1)
        axe_head = [(15, 8), (19, 4), (25, 3), (29, 7), (27, 14),
                    (22, 16), (18, 12), (15, 12)]
        outlined_polygon(axe_head, steel_shadow)
        polygon([(18, 8), (22, 5), (27, 6), (25, 12),
                 (22, 14), (18, 11)], steel)
        line(22, 6, 27, 7, steel_glint)
        line(26, 8, 24, 13, steel_light)
        outlined_polygon([(12, 7), (15, 6), (17, 9), (16, 13),
                          (13, 12)], gold)
        gem(17, 10, accent)
        rect(13, 28, 6, 2, gold)
    elif archetype == "BOW":
        # Pixel-art recurved bow with a taut string, grip, and metal tips.
        line(16, 3, 16, 29, steel_glint)
        line(16, 4, 22, 7, outline, 2)
        line(22, 7, 25, 13, base, 2)
        line(25, 13, 23, 20, base, 2)
        line(23, 20, 17, 28, outline, 2)
        line(16, 4, 11, 8, outline, 2)
        line(11, 8, 8, 14, base, 2)
        line(8, 14, 10, 21, base, 2)
        line(10, 21, 16, 28, outline, 2)
        line(16, 4, 16, 28, steel_light)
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

    return canvas

# Flat 2D silhouettes need less model-space scale than Epic Fight's original
# oversized category sprites. Scale and translation together so the grip stays
# anchored to the hand joint instead of drifting away from it.
DISPLAY_SIZE_FACTORS = {
    "SWORD": 0.90,
    "GREATSWORD": 0.78,
    "LONGSWORD": 0.84,
    "UCHIGATANA": 0.82,
    "TACHI": 0.82,
    "SPEAR": 0.78,
    "STAFF": 0.78,
    "DAGGER": 0.90,
    "SCYTHE": 0.78,
    "AXE": 0.88,
    "BOW": 0.90,
    "TRIDENT": 0.78,
}

def compact_display_transforms(display, archetype):
    factor = DISPLAY_SIZE_FACTORS[archetype]
    compact = {}
    for context, transform in display.items():
        compact[context] = {}
        for component, values in transform.items():
            if component in {"scale", "translation"}:
                compact[context][component] = [
                    round(value * factor, 3) for value in values
                ]
            else:
                compact[context][component] = values
    return compact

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
        item_display = compact_display_transforms(item_display, archetype)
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
            "swing_sound": WEAPON_SOUND_PROFILES[archetype]["swing_sound"],
            "hit_sound": WEAPON_SOUND_PROFILES[archetype]["hit_sound"],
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
