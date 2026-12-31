#!/usr/bin/env python3
"""Generate the complete weapon-type × sheath-material matrix and disposable paper sheath."""
from pathlib import Path
import json
import math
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

TEXTURE_SIZE = 64
DARK = (24, 18, 19, 255)
BRASS = (225, 184, 91, 255)
INK = (35, 25, 23, 255)
TRANSPARENT = (0, 0, 0, 0)

def _png_chunk(kind: bytes, data: bytes) -> bytes:
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

def write_png(path: Path, pixels):
    height = len(pixels)
    width = len(pixels[0]) if height else 0
    if width != TEXTURE_SIZE or height != TEXTURE_SIZE:
        raise ValueError(f"Expected {TEXTURE_SIZE}x{TEXTURE_SIZE} texture, got {width}x{height}")
    raw = b"".join(bytes([0]) + bytes(channel for pixel in row for channel in pixel) for row in pixels)
    payload = (b"\x89PNG\r\n\x1a\n"
        + _png_chunk(b"IHDR", struct.pack(">2I5B", width, height, 8, 6, 0, 0, 0))
        + _png_chunk(b"IDAT", zlib.compress(raw, 9))
        + _png_chunk(b"IEND", b""))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(payload)

def _put(pixels, x, y, color):
    if 0 <= x < TEXTURE_SIZE and 0 <= y < TEXTURE_SIZE:
        pixels[y][x] = color

def _blend_put(pixels, x, y, color):
    if not (0 <= x < TEXTURE_SIZE and 0 <= y < TEXTURE_SIZE):
        return
    old = pixels[y][x]
    alpha = color[3] / 255.0
    if alpha >= 1.0:
        pixels[y][x] = color
        return
    inv = 1.0 - alpha
    out_a = alpha + old[3] / 255.0 * inv
    if out_a <= 0:
        return
    out = tuple(round((color[i] * alpha + old[i] * old[3] / 255.0 * inv) / out_a) for i in range(3))
    pixels[y][x] = (*out, round(out_a * 255))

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

def _ellipse(pixels, cx, cy, rx, ry, color, fill=True):
    for y in range(max(0, cy - ry), min(TEXTURE_SIZE, cy + ry + 1)):
        for x in range(max(0, cx - rx), min(TEXTURE_SIZE, cx + rx + 1)):
            dx = (x - cx) / max(1, rx)
            dy = (y - cy) / max(1, ry)
            d = dx * dx + dy * dy
            if d <= 1.0 and (fill or d >= 0.72):
                _put(pixels, x, y, color)

def _polygon_mask(vertices):
    mask = [[False] * TEXTURE_SIZE for _ in range(TEXTURE_SIZE)]
    for y in range(TEXTURE_SIZE):
        for x in range(TEXTURE_SIZE):
            inside = False
            j = len(vertices) - 1
            for i, (xi, yi) in enumerate(vertices):
                xj, yj = vertices[j]
                if ((yi > y) != (yj > y)) and (x < (xj - xi) * (y - yi) / ((yj - yi) or 1e-9) + xi):
                    inside = not inside
                j = i
            mask[y][x] = inside
    return mask

def _poly(pixels, vertices, fill, outline=None, outline_width=2):
    mask = _polygon_mask(vertices)
    for y in range(TEXTURE_SIZE):
        for x in range(TEXTURE_SIZE):
            if mask[y][x]:
                _put(pixels, x, y, fill)
    if outline:
        for i, point in enumerate(vertices):
            _line(pixels, point, vertices[(i + 1) % len(vertices)], outline, outline_width)
    return mask

def _soft_shadow(pixels, mask, offset=(3, 5)):
    # Layered low-alpha offsets create a soft contact shadow without muddying the silhouette.
    ox, oy = offset
    for radius, alpha in ((4, 18), (3, 26), (2, 34), (1, 45), (0, 56)):
        for y in range(TEXTURE_SIZE):
            for x in range(TEXTURE_SIZE):
                if not mask[y][x]:
                    continue
                for dy in range(-radius, radius + 1):
                    for dx in range(-radius, radius + 1):
                        if dx * dx + dy * dy > radius * radius + 1:
                            continue
                        shade = (10, 7, 12, alpha)
                        _blend_put(pixels, x + ox + dx, y + oy + dy, shade)

def _tone(rgb, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in rgb) + (255,)

def _lerp(a, b, t):
    return tuple(round(a[i] * (1.0 - t) + b[i] * t) for i in range(3))

def _segment_point(a, b, t):
    return (round(a[0] + (b[0] - a[0]) * t), round(a[1] + (b[1] - a[1]) * t))

def _profile_for(weapon_id):
    """Return a centreline and varying case width for a naturally fitted scabbard."""
    profiles = {
        # Short blades: compact, rounded tips and tight mouths.
        "dagger": ([(18, 53), (23, 45), (29, 37), (35, 29), (43, 18)], [8, 8, 7, 5, 3]),
        "knife": ([(19, 49), (25, 42), (31, 34), (39, 24)], [7, 7, 6, 4]),
        "sai": ([(18, 47), (25, 39), (32, 31), (39, 24)], [9, 9, 8, 7]),
        # Sidearms and swords: each has its own curve, width and taper.
        "sword": ([(16, 55), (23, 46), (30, 36), (38, 25), (47, 12)], [7, 7, 6, 5, 3]),
        "longsword": ([(15, 56), (22, 46), (30, 35), (38, 24), (48, 10)], [8, 8, 7, 6, 3.5]),
        "katana": ([(13, 55), (20, 47), (27, 38), (34, 28), (42, 19), (50, 12)], [7, 7, 6.5, 6, 5, 3.5]),
        "rapier": ([(19, 56), (25, 46), (31, 36), (37, 26), (44, 13)], [5, 4.5, 4, 3.5, 2.5]),
        "cutlass": ([(14, 53), (21, 45), (29, 36), (37, 29), (45, 24), (51, 24)], [8, 8, 7, 6, 5, 3]),
        "claymore": ([(9, 57), (18, 47), (28, 36), (38, 25), (50, 10)], [11, 10, 9, 7, 4]),
        "greatsword": ([(8, 58), (18, 47), (29, 36), (40, 24), (53, 8)], [13, 12, 10, 8, 4.5]),
        "twinblade": ([(11, 54), (20, 44), (30, 34), (40, 24), (52, 12)], [8, 7, 6, 7, 8]),
        # Long hafted weapons: a fitted padded sleeve with a reinforced head cover.
        "spear": ([(15, 59), (22, 48), (30, 37), (38, 25), (48, 9)], [7, 6, 5.5, 6, 10]),
        "pike": ([(14, 61), (22, 49), (30, 37), (39, 24), (50, 7)], [6, 5.5, 5, 6, 9]),
        "lance": ([(15, 58), (23, 47), (31, 35), (40, 22), (51, 8)], [8, 7, 6, 7, 11]),
        "trident": ([(14, 60), (22, 49), (30, 37), (39, 23), (49, 8)], [7, 6, 6, 8, 13]),
        "staff": ([(17, 58), (24, 47), (32, 35), (40, 23), (48, 11)], [6, 6, 5.5, 5.5, 6]),
        "glaive": ([(14, 59), (22, 48), (30, 37), (39, 25), (49, 9)], [7, 6, 6, 8, 12]),
        "warglaive": ([(14, 57), (22, 47), (30, 36), (39, 25), (49, 12)], [8, 7, 7, 9, 12]),
        "scythe": ([(14, 60), (22, 49), (30, 38), (39, 27), (48, 13)], [7, 6, 6, 8, 12]),
    }
    return profiles.get(weapon_id)

def _sheath_shape(weapon_id):
    """Cases whose silhouette is not a simple tapered tube."""
    if weapon_id == "crossbow":
        # Rigid rectangular travel case with a shaped limb compartment and rounded corners.
        return [(8, 22), (13, 16), (50, 16), (57, 22), (56, 39),
                (51, 46), (13, 46), (7, 40)]
    if weapon_id == "bow":
        # Curved bow sleeve follows the recurve and leaves room around the grip.
        return [(13, 55), (8, 47), (11, 36), (18, 25), (29, 16),
                (41, 10), (51, 13), (55, 20), (49, 24), (41, 19),
                (31, 25), (24, 35), (20, 47), (21, 55)]
    if weapon_id in {"axe", "battleaxe", "greataxe"}:
        # Broad blade hood merges into a narrow padded haft sleeve.
        return [(7, 20), (15, 12), (31, 10), (42, 14), (52, 23),
                (50, 34), (42, 39), (31, 34), (26, 43), (22, 60),
                (15, 61), (17, 42), (11, 35), (6, 29)]
    if weapon_id in {"hammer", "warhammer", "greathammer", "mace"}:
        # Padded head cover with a reinforced neck and short haft channel.
        return [(11, 14), (45, 12), (54, 18), (56, 31), (50, 40),
                (39, 42), (28, 38), (24, 48), (21, 60), (14, 60),
                (16, 43), (10, 36), (8, 24)]
    if weapon_id == "halberd":
        # Long polearm travel sleeve; wide protective hood around the axe blade.
        return [(14, 59), (21, 48), (29, 37), (37, 25), (43, 10),
                (49, 7), (57, 13), (55, 25), (47, 32), (25, 60), (19, 62)]
    if weapon_id == "flail":
        # Chain-and-head pouch with a separate slim haft sleeve.
        return [(12, 52), (16, 41), (22, 34), (30, 31), (34, 22),
                (40, 14), (50, 13), (56, 20), (55, 31), (48, 38),
                (39, 38), (31, 47), (23, 59), (16, 59)]
    if weapon_id in {"fist"}:
        # Pair of padded hand guards held in a broad leather carrier.
        return [(12, 20), (19, 14), (30, 15), (35, 22), (42, 14),
                (52, 17), (56, 27), (51, 37), (47, 48), (38, 53),
                (29, 48), (23, 56), (14, 52), (9, 42)]
    if weapon_id == "whip":
        # Whip is coiled into a soft oval roll rather than stored as a straight sword.
        return [(14, 26), (20, 18), (33, 14), (46, 18), (53, 27),
                (54, 40), (47, 50), (34, 54), (21, 50), (13, 41)]
    return None

def _profile_mask(path, widths):
    """Rasterise a variable-width curved tube, including rounded ends."""
    mask = [[False] * TEXTURE_SIZE for _ in range(TEXTURE_SIZE)]
    if len(path) < 2 or len(path) != len(widths):
        return mask
    for y in range(TEXTURE_SIZE):
        for x in range(TEXTURE_SIZE):
            for index in range(len(path) - 1):
                ax, ay = path[index]
                bx, by = path[index + 1]
                dx, dy = bx - ax, by - ay
                length_sq = dx * dx + dy * dy
                if length_sq <= 0:
                    continue
                t = max(0.0, min(1.0, ((x - ax) * dx + (y - ay) * dy) / length_sq))
                px, py = ax + t * dx, ay + t * dy
                width = widths[index] * (1.0 - t) + widths[index + 1] * t
                if (x - px) ** 2 + (y - py) ** 2 <= (width / 2.0) ** 2:
                    mask[y][x] = True
                    break
    return mask

def _paint_mask(pixels, mask, color):
    for y in range(TEXTURE_SIZE):
        for x in range(TEXTURE_SIZE):
            if mask[y][x]:
                _put(pixels, x, y, color)

def _outline_mask(pixels, mask, color):
    for y in range(TEXTURE_SIZE):
        for x in range(TEXTURE_SIZE):
            if not mask[y][x]:
                continue
            if (x == 0 or y == 0 or x == TEXTURE_SIZE - 1 or y == TEXTURE_SIZE - 1
                or not mask[y][x - 1] or not mask[y][x + 1]
                or not mask[y - 1][x] or not mask[y + 1][x]):
                _put(pixels, x, y, color)

def _shrink_profile(widths, amount):
    return [max(1.2, width - amount) for width in widths]

def _profile_bands(pixels, path, widths, rgb):
    """Two tiny cross-straps follow the local angle of the scabbard."""
    low = _tone(rgb, -75)
    high = _tone(rgb, 76)
    for position in (0.18, 0.82):
        scaled = position * (len(path) - 1)
        index = min(len(path) - 2, int(scaled))
        t = scaled - index
        ax, ay = path[index]
        bx, by = path[index + 1]
        cx = round(ax + (bx - ax) * t)
        cy = round(ay + (by - ay) * t)
        dx, dy = bx - ax, by - ay
        length = max(1.0, math.hypot(dx, dy))
        nx, ny = -dy / length, dx / length
        width = widths[index] * (1.0 - t) + widths[index + 1] * t
        half = width * 0.48
        p1 = (round(cx - nx * half), round(cy - ny * half))
        p2 = (round(cx + nx * half), round(cy + ny * half))
        _line(pixels, p1, p2, low, 4)
        _line(pixels, (p1[0] - 1, p1[1] - 1), (p2[0] - 1, p2[1] - 1), high, 1)
        _line(pixels, p1, p2, BRASS, 1)


def _pattern_stamps(pixels, weapon_id, base):
    """Small embossed marks identify the category without pretending to be the weapon."""
    light = _tone(base, 64)
    dark = _tone(base, -55)
    cx, cy = 32, 34
    if weapon_id == "crossbow":
        _line(pixels, (18, 31), (48, 31), light, 2)
        _rect(pixels, 29, 26, 35, 36, BRASS)
        _rect(pixels, 30, 27, 34, 35, dark)
    elif weapon_id == "katana":
        _line(pixels, (22, 43), (42, 22), light, 2)
        _line(pixels, (24, 44), (44, 23), BRASS, 1)
    elif weapon_id == "rapier":
        _line(pixels, (27, 42), (40, 23), BRASS, 1)
        _ellipse(pixels, 34, 35, 5, 3, light, False)
    elif weapon_id == "cutlass":
        _line(pixels, (22, 43), (40, 22), BRASS, 2)
        _ellipse(pixels, 34, 31, 5, 4, light)
    elif weapon_id == "chakram":
        _ellipse(pixels, cx, cy, 10, 10, BRASS, False)
        _ellipse(pixels, cx, cy, 6, 6, dark, False)
        _put(pixels, cx, cy, light)
    elif weapon_id in {"axe", "battleaxe", "greataxe", "halberd", "greathammer", "hammer", "warhammer", "mace"}:
        _rect(pixels, 28, 28, 36, 37, BRASS)
        _line(pixels, (30, 30), (34, 35), dark, 2)
    elif weapon_id == "whip":
        _line(pixels, (22, 43), (42, 18), BRASS, 2)
        _ellipse(pixels, 43, 18, 5, 5, light, False)
    elif weapon_id == "flail":
        _line(pixels, (22, 42), (37, 29), BRASS, 2)
        _ellipse(pixels, 41, 25, 7, 7, light)
        _ellipse(pixels, 41, 25, 3, 3, BRASS)
    elif weapon_id == "bow":
        _line(pixels, (20, 33), (45, 25), BRASS, 1)
        _ellipse(pixels, 34, 29, 4, 4, light)
    elif weapon_id == "trident":
        _line(pixels, (31, 39), (31, 25), BRASS, 2)
        _line(pixels, (25, 29), (31, 19), light, 2)
        _line(pixels, (37, 29), (31, 19), light, 2)
    elif weapon_id in {"spear", "pike", "lance", "staff"}:
        _ellipse(pixels, 33, 31, 4, 4, BRASS)
        _ellipse(pixels, 33, 31, 2, 2, dark)
    elif weapon_id == "sai":
        # Twin prong motif; the paired side blades have distinct embossed channels.
        _line(pixels, (24, 26), (24, 38), light, 2)
        _line(pixels, (40, 26), (40, 38), light, 2)
        _line(pixels, (32, 28), (32, 40), BRASS, 2)
    elif weapon_id == "fist":
        for x in (24, 30, 36):
            _rect(pixels, x, 26, x + 3, 31, light)
        _line(pixels, (22, 38), (40, 38), BRASS, 1)
    else:
        _ellipse(pixels, 33, 31, 4, 4, BRASS)
        _put(pixels, 33, 31, dark)


def _material_texture(pixels, mask, material_id, rgb):
    light = _tone(rgb, 34)
    mid = _tone(rgb, 4)
    dark = _tone(rgb, -32)
    metallic = material_id in {
        "copper", "bronze", "chainmail", "iron", "gold", "silver", "steel", "obsidian",
        "amethyst", "prismarine", "quartz", "diamond", "netherite", "echo_crystal",
        "dragon_scale", "et_pyronzyte", "et_amber", "et_ancienzyte", "dac_bronze",
        "dac_crimson", "spell_fire", "spell_ice", "spell_lightning", "spell_holy",
        "spell_ender", "spell_blood", "spell_evocation", "spell_nature", "spell_eldritch",
        "botania_manasteel", "botania_terrasteel", "extrabotany_photonium", "extrabotany_orichalcos"
    }
    textile = material_id in {"wool", "canvas", "reinforced_canvas", "dac_cursed_silk", "et_basalt_fiber"}
    scale = material_id in {"scute", "dragon_scale", "netherite", "dac_crimson"}
    for y in range(TEXTURE_SIZE):
        for x in range(TEXTURE_SIZE):
            if not mask[y][x]:
                continue
            # A broad top-left highlight and right-side falloff give the scabbard a rounded bevel.
            across = (x + y * 0.35) % 64
            shade = 26 - int(across * 0.78)
            if y < 22:
                shade += 8
            if x > 43:
                shade -= 12
            color = _tone(rgb, shade)
            # Fine deterministic grain is deliberately restrained at Minecraft inventory scale.
            noise = ((x * 37 + y * 19 + len(material_id) * 13) % 13) - 6
            color = _tone(tuple(color[:3]), noise)
            if textile and ((x + y * 2) % 7 == 0 or (x * 2 + y) % 9 == 0):
                color = _tone(rgb, 24 if (x + y) % 2 == 0 else -18)
            elif scale and ((x + y * 2) % 9 < 3):
                color = light
            elif metallic and ((x + 2 * y) % 17 == 0):
                color = light
            elif material_id in {"leather", "raw_hide", "tanned_leather", "studded_leather"} and (x * 5 + y * 3) % 19 == 0:
                color = dark
            if x < 20:
                color = _tone(tuple(color[:3]), 14)
            if x > 44:
                color = _tone(tuple(color[:3]), -12)
            pixels[y][x] = color

def _draw_stitches(pixels, a, b, color, every=6, width=1):
    dx = b[0] - a[0]
    dy = b[1] - a[1]
    distance = max(abs(dx), abs(dy))
    for step in range(2, distance, every):
        t = step / max(1, distance)
        x, y = _segment_point(a, b, t)
        _rect(pixels, x - width, y - width, x + width, y + width, color)

def _draw_sheath_bands(pixels, weapon_id, rgb, profile=None):
    hi = _tone(rgb, 76)
    lo = _tone(rgb, -75)
    if profile is not None:
        _profile_bands(pixels, profile[0], profile[1], rgb)
    elif weapon_id == "crossbow":
        for x in (19, 45):
            _rect(pixels, x - 2, 17, x + 2, 45, lo)
            _line(pixels, (x - 1, 18), (x - 1, 44), hi, 1)
    elif weapon_id == "chakram":
        _ellipse(pixels, 32, 32, 25, 25, BRASS, False)
    elif weapon_id == "whip":
        _line(pixels, (19, 31), (46, 31), lo, 4)
        _line(pixels, (20, 30), (45, 30), hi, 1)
        _ellipse(pixels, 33, 31, 5, 5, BRASS)
    elif weapon_id in {"fist", "sai"}:
        _rect(pixels, 13, 39, 51, 42, lo)
        _line(pixels, (14, 39), (50, 39), hi, 1)

def _draw_polearm_head_cover(pixels, weapon_id, rgb):
    """Add a protective shaped hood to the business end of polearms and hooked blades."""
    outline = _tone(rgb, -88)
    inner = (*rgb, 255)
    highlight = _tone(rgb, 62)

    if weapon_id == "scythe":
        # Curved sickle hood follows the hook instead of ending in a pointed sword tip.
        shape = [(37, 22), (40, 13), (47, 7), (56, 5), (61, 9),
                 (57, 16), (51, 20), (44, 23), (41, 28)]
        mask = _polygon_mask(shape)
        _soft_shadow(pixels, mask, (2, 4))
        _paint_mask(pixels, mask, outline)
        inner_shape = [(round(48 + (x - 48) * 0.82), round(16 + (y - 16) * 0.82))
                       for x, y in shape]
        inner_mask = _polygon_mask(inner_shape)
        _paint_mask(pixels, inner_mask, inner)
        _material_texture(pixels, inner_mask, "steel" if "steel" in MATERIAL_COLORS else "iron", rgb)
        _line(pixels, (40, 20), (49, 10), highlight, 2)
        _line(pixels, (49, 10), (58, 8), BRASS, 1)
        _ellipse(pixels, 43, 22, 3, 3, BRASS)
    elif weapon_id == "glaive":
        # Leaf-shaped blade cover with a closed rounded tip and reinforced shoulder.
        shape = [(40, 24), (39, 16), (45, 7), (54, 4), (60, 9),
                 (57, 18), (49, 25), (44, 29)]
        mask = _polygon_mask(shape)
        _soft_shadow(pixels, mask, (2, 4))
        _paint_mask(pixels, mask, outline)
        inner_shape = [(round(49 + (x - 49) * 0.80), round(16 + (y - 16) * 0.80))
                       for x, y in shape]
        inner_mask = _polygon_mask(inner_shape)
        _paint_mask(pixels, inner_mask, inner)
        _line(pixels, (43, 21), (55, 8), highlight, 2)
        _ellipse(pixels, 44, 25, 2, 2, BRASS)
    elif weapon_id == "warglaive":
        # Hooked crescent cover follows the forward-curving glaive blade.
        shape = [(39, 24), (42, 15), (50, 7), (59, 7), (61, 13),
                 (56, 19), (49, 23), (44, 30)]
        mask = _polygon_mask(shape)
        _soft_shadow(pixels, mask, (2, 4))
        _paint_mask(pixels, mask, outline)
        inner_shape = [(round(50 + (x - 50) * 0.80), round(17 + (y - 17) * 0.80))
                       for x, y in shape]
        inner_mask = _polygon_mask(inner_shape)
        _paint_mask(pixels, inner_mask, inner)
        _line(pixels, (43, 22), (53, 10), highlight, 2)
        _line(pixels, (53, 10), (59, 10), BRASS, 1)
        _ellipse(pixels, 44, 26, 2, 2, BRASS)
    elif weapon_id == "trident":
        # Three individual padded prong caps make the forked head readable and protected.
        for cx, cy, rx, ry in ((45, 13, 4, 6), (51, 8, 4, 6), (57, 13, 4, 6)):
            _ellipse(pixels, cx + 1, cy + 2, rx + 1, ry + 1, outline)
            _ellipse(pixels, cx, cy, rx, ry, inner)
            _line(pixels, (cx - 1, cy - 3), (cx + 1, cy - 1), highlight, 1)
        _line(pixels, (45, 19), (57, 19), BRASS, 2)

def sheath_pixels(weapon_id, material_id):
    pixels = [[TRANSPARENT for _ in range(TEXTURE_SIZE)] for _ in range(TEXTURE_SIZE)]
    rgb = MATERIAL_COLORS[material_id]
    highlight = _tone(rgb, 58)
    outline = _tone(rgb, -88)
    shape = _sheath_shape(weapon_id)
    profile = _profile_for(weapon_id)

    if weapon_id == "chakram":
        # Flat round leather carrier: the centre stays covered, with a stitched raised rim.
        mask = [[False] * TEXTURE_SIZE for _ in range(TEXTURE_SIZE)]
        for py in range(TEXTURE_SIZE):
            for px in range(TEXTURE_SIZE):
                dx, dy = (px - 32) / 1.0, (py - 32) / 0.92
                mask[py][px] = dx * dx + dy * dy <= 23 * 23
        _soft_shadow(pixels, mask, (3, 5))
        _paint_mask(pixels, mask, outline)
        inner = [[False] * TEXTURE_SIZE for _ in range(TEXTURE_SIZE)]
        for py in range(TEXTURE_SIZE):
            for px in range(TEXTURE_SIZE):
                dx, dy = px - 32, (py - 32) / 0.92
                inner[py][px] = dx * dx + dy * dy <= 20 * 20
        _paint_mask(pixels, inner, (*rgb, 255))
        _material_texture(pixels, inner, material_id, rgb)
        _ellipse(pixels, 32, 32, 16, 15, _tone(rgb, -28), False)
        _ellipse(pixels, 32, 32, 13, 12, highlight, False)
        _line(pixels, (20, 27), (44, 27), outline, 2)
        _line(pixels, (21, 26), (43, 26), highlight, 1)
        _ellipse(pixels, 32, 42, 5, 4, BRASS)
        _ellipse(pixels, 31, 41, 2, 2, (255, 238, 173, 255))
        _draw_stitches(pixels, (13, 32), (51, 32), BRASS, every=7)
        return pixels

    if weapon_id == "whip":
        # A coiled whip is carried in a soft, oval case with a tied leather keeper.
        mask = [[False] * TEXTURE_SIZE for _ in range(TEXTURE_SIZE)]
        for py in range(TEXTURE_SIZE):
            for px in range(TEXTURE_SIZE):
                dx, dy = (px - 33) / 1.0, (py - 32) / 0.82
                mask[py][px] = dx * dx + dy * dy <= 19 * 19
        _soft_shadow(pixels, mask, (3, 5))
        _paint_mask(pixels, mask, outline)
        inner = [[False] * TEXTURE_SIZE for _ in range(TEXTURE_SIZE)]
        for py in range(TEXTURE_SIZE):
            for px in range(TEXTURE_SIZE):
                dx, dy = px - 33, (py - 32) / 0.82
                inner[py][px] = dx * dx + dy * dy <= 16 * 16
        _paint_mask(pixels, inner, (*rgb, 255))
        _material_texture(pixels, inner, material_id, rgb)
        _ellipse(pixels, 33, 32, 12, 10, _tone(rgb, -22), False)
        _ellipse(pixels, 33, 32, 9, 7, highlight, False)
        _line(pixels, (19, 30), (47, 30), outline, 4)
        _line(pixels, (20, 29), (46, 29), BRASS, 1)
        _line(pixels, (23, 42), (41, 21), _tone(rgb, -42), 2)
        _ellipse(pixels, 33, 32, 3, 3, BRASS)
        _ellipse(pixels, 32, 31, 1, 1, (255, 238, 173, 255))
        _draw_stitches(pixels, (19, 39), (45, 24), BRASS, every=6)
        return pixels

    if weapon_id == "flail":
        # The head sits in a rounded pouch; a separate fitted sleeve protects the handle.
        pouch_mask = [[False] * TEXTURE_SIZE for _ in range(TEXTURE_SIZE)]
        for py in range(TEXTURE_SIZE):
            for px in range(TEXTURE_SIZE):
                dx, dy = (px - 43) / 1.0, (py - 21) / 0.82
                pouch_mask[py][px] = dx * dx + dy * dy <= 11 * 11
        shaft = _profile_mask([(15, 57), (22, 49), (29, 42), (36, 34)], [5, 5, 5, 5])
        mask = [[pouch_mask[py][px] or shaft[py][px] for px in range(TEXTURE_SIZE)]
                for py in range(TEXTURE_SIZE)]
        _soft_shadow(pixels, mask, (3, 5))
        _paint_mask(pixels, mask, outline)
        _outline_mask(pixels, mask, outline)
        _ellipse(pixels, 43, 21, 8, 7, (*rgb, 255))
        _ellipse(pixels, 43, 21, 6, 5, highlight)
        _ellipse(pixels, 43, 21, 3, 3, BRASS)
        _paint_mask(pixels, shaft, (*rgb, 255))
        _line(pixels, (16, 56), (35, 35), highlight, 2)
        _line(pixels, (19, 58), (38, 37), _tone(rgb, -35), 1)
        _line(pixels, (31, 36), (39, 29), BRASS, 2)
        _draw_stitches(pixels, (16, 54), (33, 37), BRASS, every=5)
        return pixels

    if shape is not None:
        outer_mask = _polygon_mask(shape)
        _soft_shadow(pixels, outer_mask, (3, 5))
        _paint_mask(pixels, outer_mask, outline)
        _outline_mask(pixels, outer_mask, outline)
        cx = sum(p[0] for p in shape) / len(shape)
        cy = sum(p[1] for p in shape) / len(shape)
        inner_shape = [(round(cx + (px - cx) * 0.84), round(cy + (py - cy) * 0.84))
                       for px, py in shape]
        inner_mask = _polygon_mask(inner_shape)
        _paint_mask(pixels, inner_mask, (*rgb, 255))
        _material_texture(pixels, inner_mask, material_id, rgb)
        _outline_mask(pixels, inner_mask, _tone(rgb, -42))
    elif profile is not None:
        path, widths = profile
        outer_mask = _profile_mask(path, widths)
        _soft_shadow(pixels, outer_mask, (3, 5))
        _paint_mask(pixels, outer_mask, outline)
        _outline_mask(pixels, outer_mask, outline)
        inner_mask = _profile_mask(path, _shrink_profile(widths, 2.8))
        _paint_mask(pixels, inner_mask, (*rgb, 255))
        _material_texture(pixels, inner_mask, material_id, rgb)
        # Recessed centre channel and the raised lit edge make the curved sheath read as a case.
        _line(pixels, (path[0][0] - 1, path[0][1] - 1),
              (path[-1][0] - 1, path[-1][1] - 1), highlight, 1)
        _line(pixels, (path[0][0] + 2, path[0][1] + 2),
              (path[-1][0] + 2, path[-1][1] + 2), _tone(rgb, -48), 1)
        # Rounded end caps and a reinforced opening keep the silhouette from looking like a bare blade.
        _ellipse(pixels, path[0][0], path[0][1], max(2, round(widths[0] / 2) - 1),
                 max(2, round(widths[0] / 2) - 1), _tone(rgb, -12))
        _ellipse(pixels, path[-1][0], path[-1][1], max(2, round(widths[-1] / 2) + 1),
                 max(2, round(widths[-1] / 2) + 1), BRASS)
        _ellipse(pixels, path[-1][0] - 1, path[-1][1] - 1, 2, 2, highlight)
        _draw_stitches(pixels, path[0], path[-1], BRASS, every=7)
    else:
        raise ValueError(f"No sheath silhouette defined for weapon category: {weapon_id}")

    # Custom hardware follows the shape instead of drawing the same diagonal stripe on every item.
    _draw_sheath_bands(pixels, weapon_id, rgb, profile)
    _pattern_stamps(pixels, weapon_id, rgb)

    if weapon_id in {"scythe", "glaive", "warglaive", "trident"}:
        _draw_polearm_head_cover(pixels, weapon_id, rgb)
    if weapon_id in {"axe", "battleaxe", "greataxe", "halberd"}:
        # The broad hood is the functional part: add a bright bevel to the cutting edge.
        _line(pixels, (13, 18), (45, 17), highlight, 2)
        _line(pixels, (14, 19), (46, 18), BRASS, 1)
        _ellipse(pixels, 24, 29, 3, 3, BRASS)
        _ellipse(pixels, 23, 28, 1, 1, (255, 238, 173, 255))
    if weapon_id in {"hammer", "warhammer", "greathammer", "mace"}:
        # Hammer heads get cushioned corners and two solid retaining straps.
        _ellipse(pixels, 17, 23, 3, 3, BRASS)
        _ellipse(pixels, 49, 23, 3, 3, BRASS)
        _line(pixels, (14, 30), (51, 30), highlight, 2)
    if weapon_id == "bow":
        _line(pixels, (16, 48), (45, 15), BRASS, 2)
        _ellipse(pixels, 29, 34, 5, 4, BRASS)
        _ellipse(pixels, 28, 33, 2, 2, highlight)
    if weapon_id == "crossbow":
        _rect(pixels, 23, 16, 41, 21, BRASS)
        _rect(pixels, 25, 17, 39, 19, highlight)
        _line(pixels, (13, 24), (52, 24), highlight, 2)
        _draw_stitches(pixels, (13, 43), (51, 43), BRASS, every=6)
    if weapon_id in {"fist", "sai"}:
        for x, y in ((18, 24), (30, 22), (42, 24), (24, 45), (38, 45)):
            _ellipse(pixels, x, y, 2, 2, BRASS)
            _put(pixels, x - 1, y - 1, (255, 238, 173, 255))
    return pixels


def paper_wrap_pixels():
    pixels = [[TRANSPARENT for _ in range(TEXTURE_SIZE)] for _ in range(TEXTURE_SIZE)]
    paper = (230, 220, 190, 255)
    fold = (185, 164, 126, 255)
    shadow = (113, 91, 67, 255)
    mask = _polygon_mask([(13, 54), (39, 12), (53, 18), (25, 60), (18, 60)])
    _soft_shadow(pixels, mask, (3, 5))
    _poly(pixels, [(13, 54), (39, 12), (53, 18), (25, 60), (18, 60)], paper, shadow, 2)
    _line(pixels, (18, 53), (42, 16), (249, 242, 218, 255), 3)
    _line(pixels, (23, 56), (48, 19), fold, 2)
    _line(pixels, (15, 47), (27, 55), shadow, 1)
    _line(pixels, (35, 20), (48, 26), shadow, 1)
    # Wrapped twine and a small wax seal make this recognisably disposable.
    _line(pixels, (21, 43), (34, 51), (113, 79, 45, 255), 3)
    _line(pixels, (22, 42), (35, 50), (220, 188, 125, 255), 1)
    _ellipse(pixels, 34, 49, 5, 5, (106, 39, 36, 255))
    _ellipse(pixels, 33, 48, 3, 3, (196, 75, 58, 255))
    _put(pixels, 32, 47, BRASS)
    # Ragged folded corners and a paper grain.
    for x, y in ((17, 52), (20, 54), (44, 19), (47, 21), (27, 42), (37, 30)):
        _put(pixels, x, y, fold)
    return pixels

def main():
    # Clear previous generated recipes so removed legacy patterns cannot shadow the dynamic recipe.
    if OUT.exists():
        shutil.rmtree(OUT)

    assets = OUT / "assets/worldsbeyond/models/item"
    textures = OUT / "assets/worldsbeyond/textures/item"
    entity_textures = OUT / "assets/worldsbeyond/textures/entity"
    recipes = OUT / "data/worldsbeyond/recipes"
    total = 0

    # Every weapon/material pair gets a distinct inventory model and silhouette.
    for weapon_id, _ in WEAPON_TYPES:
        for material_id, ingredient in MATERIALS:
            item_id = f"weapon_sheath_{weapon_id}_{material_id}"
            write_json(assets / f"{item_id}.json", {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"worldsbeyond:item/{item_id}"},
            })
            write_png(textures / f"{item_id}.png", sheath_pixels(weapon_id, material_id))
            total += 1

    # Back renders use a compact archetype set but retain all 44 material finishes.
    # This keeps the Curios renderer material-accurate without creating 1,452 separate render layers.
    entity_styles = {
        "sword": "sword",
        "greatsword": "greatsword",
        "katana": "katana",
        "dagger": "dagger",
        "polearm": "spear",
        "trident": "trident",
        "axe": "axe",
        "bow": "bow",
    }
    for style, weapon_id in entity_styles.items():
        for material_id, _ in MATERIALS:
            write_png(
                entity_textures / f"weapon_sheath_{style}_{material_id}.png",
                sheath_pixels(weapon_id, material_id),
            )
    write_png(entity_textures / "paper_weapon_sheath.png", paper_wrap_pixels())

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
    print(f"Generated {total} permanent sheath variants, {len(entity_styles) * len(MATERIALS)} material-aware back textures, 44 material recipes and one disposable paper sheath.")
    if total != 1452:
        raise SystemExit(f"Expected 1452 variants, generated {total}.")

if __name__ == "__main__":
    main()
