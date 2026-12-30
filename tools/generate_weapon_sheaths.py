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

def _sheath_shape(weapon_id):
    # Category-specific scabbards, guards and protective cases.
    if weapon_id == "crossbow":
        return [(8, 24), (15, 17), (49, 17), (57, 24), (55, 42), (14, 46), (7, 39)]
    if weapon_id == "bow":
        return [(13, 54), (8, 46), (15, 34), (24, 23), (36, 14), (48, 10), (54, 15),
                (49, 23), (39, 31), (30, 42), (23, 55)]
    if weapon_id == "chakram":
        return None
    if weapon_id == "whip":
        return [(12, 49), (15, 34), (22, 21), (33, 12), (47, 13), (51, 22),
                (42, 27), (32, 24), (25, 34), (22, 53), (16, 57)]
    if weapon_id == "flail":
        return [(12, 42), (18, 24), (31, 15), (47, 18), (53, 30), (45, 43),
                (33, 47), (21, 57), (14, 53)]
    if weapon_id in {"fist", "sai"}:
        return [(17, 18), (45, 16), (51, 24), (48, 46), (42, 54), (19, 52), (13, 43)]
    if weapon_id in {"dagger", "knife"}:
        return [(17, 47), (39, 18), (48, 23), (27, 53), (21, 56)]
    if weapon_id == "rapier":
        return [(20, 54), (42, 12), (47, 14), (25, 58), (21, 58)]
    if weapon_id == "katana":
        return [(12, 52), (23, 35), (37, 17), (49, 14), (44, 26), (27, 45), (19, 57)]
    if weapon_id == "cutlass":
        return [(12, 49), (25, 28), (43, 13), (53, 19), (43, 35), (24, 55), (17, 56)]
    if weapon_id == "longsword":
        return [(13, 54), (39, 13), (49, 18), (23, 59), (17, 60)]
    if weapon_id == "claymore":
        return [(9, 51), (34, 10), (50, 15), (27, 60), (16, 59)]
    if weapon_id == "greatsword":
        return [(7, 49), (33, 7), (54, 14), (29, 61), (14, 58)]
    if weapon_id == "sword":
        return [(14, 53), (39, 15), (48, 20), (24, 58), (18, 59)]
    if weapon_id == "twinblade":
        return [(13, 53), (35, 18), (43, 14), (53, 21), (25, 58), (19, 59)]
    if weapon_id in {"greataxe", "battleaxe", "axe"}:
        return [(8, 45), (35, 12), (47, 10), (58, 21), (55, 35), (26, 59), (17, 56)]
    if weapon_id == "halberd":
        return [(7, 48), (35, 9), (50, 13), (55, 24), (26, 59), (16, 56)]
    if weapon_id == "greathammer":
        return [(9, 45), (33, 12), (53, 12), (58, 24), (26, 59), (16, 56)]
    if weapon_id == "warhammer":
        return [(11, 45), (35, 12), (52, 16), (56, 30), (27, 58), (17, 55)]
    if weapon_id == "hammer":
        return [(13, 46), (35, 13), (49, 18), (53, 29), (25, 57), (18, 55)]
    if weapon_id == "mace":
        return [(12, 47), (36, 13), (52, 18), (54, 31), (26, 58), (17, 55)]
    if weapon_id == "scythe":
        return [(8, 47), (31, 19), (44, 8), (56, 11), (50, 26), (37, 24), (23, 57), (15, 59)]
    if weapon_id == "glaive":
        return [(11, 50), (36, 13), (51, 13), (47, 28), (24, 59), (17, 57)]
    if weapon_id == "warglaive":
        return [(12, 48), (32, 12), (47, 9), (55, 20), (51, 32), (25, 59), (18, 57)]
    if weapon_id == "spear":
        return [(18, 56), (44, 8), (51, 11), (25, 60), (21, 61)]
    if weapon_id == "pike":
        return [(16, 59), (45, 5), (53, 9), (24, 63), (20, 63)]
    if weapon_id == "lance":
        return [(16, 57), (41, 9), (55, 12), (26, 61), (19, 60)]
    if weapon_id == "trident":
        return [(15, 56), (39, 11), (44, 5), (49, 11), (56, 8), (28, 62), (19, 60)]
    if weapon_id == "staff":
        return [(19, 56), (43, 8), (51, 11), (27, 60), (21, 60)]
    if weapon_id == "lance":
        return [(17, 57), (42, 9), (55, 14), (26, 61), (19, 60)]
    if weapon_id == "greathammer":
        return [(9, 45), (33, 12), (53, 12), (58, 24), (26, 59), (16, 56)]
    if weapon_id == "sai":
        return [(17, 18), (45, 16), (51, 24), (48, 46), (42, 54), (19, 52), (13, 43)]
    return [(14, 52), (39, 14), (49, 19), (24, 58), (18, 58)]

def _pattern_stamps(pixels, weapon_id, base):
    light = _tone(base, 64)
    dark = _tone(base, -55)
    cx, cy = 32, 34
    if weapon_id in {"crossbow"}:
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
    elif weapon_id in {"bow"}:
        _line(pixels, (20, 33), (45, 25), BRASS, 1)
        _ellipse(pixels, 34, 29, 4, 4, light)
    elif weapon_id == "trident":
        _line(pixels, (31, 39), (31, 25), BRASS, 2)
        _line(pixels, (25, 29), (31, 19), light, 2)
        _line(pixels, (37, 29), (31, 19), light, 2)
    elif weapon_id in {"spear", "pike", "lance", "staff"}:
        _ellipse(pixels, 33, 31, 4, 4, BRASS)
        _ellipse(pixels, 33, 31, 2, 2, dark)
    elif weapon_id in {"fist", "sai"}:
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

def _draw_sheath_bands(pixels, weapon_id, rgb):
    hi = _tone(rgb, 76)
    lo = _tone(rgb, -75)
    if weapon_id == "crossbow":
        for x in (20, 44):
            _rect(pixels, x - 2, 18, x + 2, 44, lo)
            _line(pixels, (x - 1, 19), (x - 1, 43), hi, 1)
    elif weapon_id == "chakram":
        _ellipse(pixels, 32, 34, 27, 27, BRASS, False)
    elif weapon_id in {"fist", "sai"}:
        _rect(pixels, 15, 38, 49, 41, lo)
        _line(pixels, (16, 38), (48, 38), hi, 1)
    else:
        _line(pixels, (18, 43), (43, 13), lo, 7)
        _line(pixels, (18, 42), (43, 12), hi, 2)
        _line(pixels, (24, 51), (49, 21), lo, 3)
        _line(pixels, (24, 50), (48, 20), BRASS, 1)

def sheath_pixels(weapon_id, material_id):
    pixels = [[TRANSPARENT for _ in range(TEXTURE_SIZE)] for _ in range(TEXTURE_SIZE)]
    rgb = MATERIAL_COLORS[material_id]
    highlight = _tone(rgb, 58)
    outline = _tone(rgb, -88)
    shape = _sheath_shape(weapon_id)

    if weapon_id == "chakram":
        mask = [[False] * TEXTURE_SIZE for _ in range(TEXTURE_SIZE)]
        _ellipse(pixels, 33, 33, 24, 24, outline)
        _ellipse(pixels, 32, 32, 21, 21, (*rgb, 255))
        _ellipse(pixels, 32, 32, 17, 17, (*_tone(rgb, 23), 255))
        for y in range(TEXTURE_SIZE):
            for x in range(TEXTURE_SIZE):
                dx, dy = x - 32, y - 32
                mask[y][x] = 18 * 18 <= dx * dx + dy * dy <= 21 * 21
        _soft_shadow(pixels, mask, (2, 4))
        _ellipse(pixels, 32, 32, 11, 11, outline)
        _ellipse(pixels, 32, 32, 8, 8, TRANSPARENT)
        _ellipse(pixels, 22, 20, 4, 2, (*highlight[:3], 255))
        _ellipse(pixels, 44, 42, 3, 2, BRASS)
        _draw_stitches(pixels, (16, 32), (48, 32), BRASS, every=8)
        return pixels

    mask = _polygon_mask(shape)
    _soft_shadow(pixels, mask, (3, 5))
    _poly(pixels, shape, outline, outline, 2)
    inner = []
    cx = sum(p[0] for p in shape) / len(shape)
    cy = sum(p[1] for p in shape) / len(shape)
    for x, y in shape:
        inner.append((round(cx + (x - cx) * 0.79), round(cy + (y - cy) * 0.79)))
    inner_mask = _poly(pixels, inner, (*rgb, 255), _tone(rgb, -50), 1)
    _material_texture(pixels, inner_mask, material_id, rgb)

    # Raised bevels, inset groove, and a thin metallic throat create a readable 3D casing.
    if weapon_id == "crossbow":
        _line(pixels, (13, 23), (51, 23), highlight, 2)
        _line(pixels, (13, 39), (51, 39), outline, 2)
        _rect(pixels, 26, 16, 38, 22, BRASS)
        _rect(pixels, 28, 17, 36, 21, highlight)
        _draw_stitches(pixels, (14, 43), (50, 42), BRASS, every=6)
    elif weapon_id == "bow":
        _line(pixels, (15, 48), (47, 16), highlight, 2)
        _line(pixels, (20, 51), (51, 20), outline, 1)
        _ellipse(pixels, 34, 27, 5, 5, BRASS)
        _ellipse(pixels, 34, 27, 2, 2, highlight)
    elif weapon_id in {"fist", "sai"}:
        _rect(pixels, 17, 22, 47, 26, outline)
        _line(pixels, (18, 23), (46, 23), highlight, 2)
        for x in (21, 29, 37, 45):
            _ellipse(pixels, x, 47, 2, 2, BRASS)
    else:
        _line(pixels, (16, 52), (43, 15), highlight, 3)
        _line(pixels, (22, 55), (49, 22), outline, 2)
        _line(pixels, (21, 51), (45, 18), _tone(rgb, 82), 1)
        # Throat/collar at the mouth and reinforced end cap at the tip.
        _line(pixels, (39, 15), (50, 21), BRASS, 4)
        _line(pixels, (40, 14), (50, 19), highlight, 1)
        _line(pixels, (16, 52), (23, 57), BRASS, 4)
        _line(pixels, (17, 52), (22, 56), highlight, 1)
        _draw_stitches(pixels, (19, 49), (41, 20), BRASS, every=7)

    _draw_sheath_bands(pixels, weapon_id, rgb)
    _pattern_stamps(pixels, weapon_id, rgb)
    # Tiny inset rivets catch light; paired bright/dark pixels create bevelled depth.
    for x, y in ((22, 47), (30, 35), (38, 24)):
        _ellipse(pixels, x + 1, y + 1, 2, 2, outline)
        _ellipse(pixels, x, y, 2, 2, BRASS)
        _put(pixels, x - 1, y - 1, (255, 238, 173, 255))
    _put(pixels, 16, 53, highlight)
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
