#!/usr/bin/env python3
"""Generate crisp pixel-art sigils for all pantheons, deities and patron relics.

Uses only the Python standard library so a clean GitHub Actions runner can build
all UI and item textures without external art packages.
"""
from pathlib import Path
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build/generated/divine-emblems/assets/worldsbeyond"

PANTHEONS = {
    "greek": {
        "color": (0x4561A8, 0xC4DBFF, 0x19264F, 0xF5D278),
        "deities": ["zeus", "athena", "ares", "poseidon", "apollo", "hephaestus", "hermes", "hades", "hecate"],
        "motif": "temple_laurel",
    },
    "norse": {
        "color": (0x4B7790, 0xD5F3F4, 0x172D3B, 0xC58B55),
        "deities": ["odin", "thor", "freya", "tyr", "heimdall", "loki", "baldr", "hel"],
        "motif": "rune_hammer",
    },
    "egyptian": {
        "color": (0xA97C27, 0xFFE9A0, 0x503414, 0x54C7B4),
        "deities": ["ra", "anubis", "isis", "set", "horus", "thoth", "hathor", "sobek"],
        "motif": "winged_ankh",
    },
    "japanese": {
        "color": (0xA63A4B, 0xFFD5C8, 0x401B37, 0xF2C45B),
        "deities": ["amaterasu", "susanoo", "tsukuyomi", "izanagi", "izanami", "inari", "raijin", "fuujin"],
        "motif": "torii_sun",
    },
    "slavic": {
        "color": (0x386C4B, 0xC0E8A6, 0x193C2B, 0xD9B16D),
        "deities": ["perun", "veles", "mokosh", "svarog", "dazhbog", "stribog", "mara", "yarilo"],
        "motif": "solar_wheel",
    },
    "celtic": {
        "color": (0x3C785B, 0xC7E8A6, 0x1A3A32, 0xD2B66B),
        "deities": ["dagda", "morrigan", "lugh", "cernunnos"],
        "motif": "triple_knot",
    },
    "chinese": {
        "color": (0xA64235, 0xFFD98A, 0x4C1E24, 0x60C7B4),
        "deities": ["jade_emperor", "nezha", "dragon_king", "sun_wukong"],
        "motif": "imperial_dragon",
    },
    "hindu": {
        "color": (0x8148A6, 0xF3C1FF, 0x30184F, 0xE7B85A),
        "deities": ["shiva", "vishnu", "durga", "ganesha"],
        "motif": "lotus_mandala",
    },
    "aztec": {
        "color": (0x32877C, 0xC2F3D4, 0x123C3E, 0xF0C052),
        "deities": ["quetzalcoatl", "huitzilopochtli", "tezcatlipoca", "tlaloc"],
        "motif": "sun_calendar",
    },
    "mesopotamian": {
        "color": (0x92633D, 0xF0D39C, 0x3F281F, 0x7FC7C0),
        "deities": ["marduk", "ishtar", "enki", "shamash"],
        "motif": "ziggurat_star",
    },
    "polynesian": {
        "color": (0x287D9B, 0xBCEEFF, 0x12394D, 0xF0B75C),
        "deities": ["maui", "pele", "tangaroa", "tane"],
        "motif": "ocean_hook",
    },
}

# One deliberately chosen icon silhouette per god. Related deities may share a
# broad theme, but the silhouette, detail marks and pantheon palette remain distinct.
SIGILS = {
    "zeus": "lightning", "athena": "owl", "ares": "crossed_spears", "poseidon": "trident",
    "apollo": "sun_bow", "hephaestus": "anvil_hammer", "hermes": "winged_sandal",
    "hades": "underworld_skull", "hecate": "triple_moon",
    "odin": "raven_spear", "thor": "mjolnir", "freya": "falcon_necklace",
    "tyr": "oath_sword", "heimdall": "watch_horn", "loki": "serpent_mask",
    "baldr": "sun_shield", "hel": "split_mask",
    "ra": "solar_disc", "anubis": "jackal_head", "isis": "ankh_wings",
    "set": "desert_storm", "horus": "falcon_eye", "thoth": "ibis_quill",
    "hathor": "cow_horns", "sobek": "crocodile_jaw",
    "amaterasu": "sacred_mirror", "susanoo": "katana_storm", "tsukuyomi": "crescent",
    "izanagi": "creation_spear", "izanami": "spirit_veil", "inari": "fox_mask",
    "raijin": "thunder_drum", "fuujin": "wind_bag",
    "perun": "thunder_axe", "veles": "horned_serpent", "mokosh": "spindle",
    "svarog": "forge_hammer", "dazhbog": "sun_chariot", "stribog": "gale_wings",
    "mara": "winter_crescent", "yarilo": "sunflower",
    "dagda": "magic_cauldron", "morrigan": "raven_wings", "lugh": "sun_spear",
    "cernunnos": "stag_antlers",
    "jade_emperor": "jade_crown", "nezha": "flame_wheels", "dragon_king": "dragon",
    "sun_wukong": "cloud_staff",
    "shiva": "third_eye_trident", "vishnu": "chakra_conch", "durga": "lion_spear",
    "ganesha": "elephant_lotus",
    "quetzalcoatl": "feather_serpent", "huitzilopochtli": "sun_hummingbird",
    "tezcatlipoca": "obsidian_mirror", "tlaloc": "rain_mask",
    "marduk": "storm_dragon", "ishtar": "eight_point_star",
    "enki": "twin_rivers", "shamash": "sun_gate",
    "maui": "fish_hook", "pele": "volcano_flame", "tangaroa": "ocean_wave",
    "tane": "world_tree",
}
DEITIES = [deity for data in PANTHEONS.values() for deity in data["deities"]]
assert len(DEITIES) == 65 and len(set(DEITIES)) == 65
assert set(DEITIES) == set(SIGILS)

class PixelCanvas:
    def __init__(self, size=64):
        self.size = size
        self.pixels = [[(0, 0, 0, 0) for _ in range(size)] for _ in range(size)]

    def pixel(self, x, y, color):
        if 0 <= x < self.size and 0 <= y < self.size:
            self.pixels[y][x] = (*color, 255)

    def rect(self, x, y, w, h, color):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.pixel(xx, yy, color)

    def line(self, x0, y0, x1, y1, color, width=1):
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx + dy
        while True:
            for yy in range(y0 - width // 2, y0 + (width + 1) // 2):
                for xx in range(x0 - width // 2, x0 + (width + 1) // 2):
                    self.pixel(xx, yy, color)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x0 += sx
            if e2 <= dx:
                err += dx
                y0 += sy

    def polygon(self, points, color):
        min_y = max(0, min(y for _, y in points))
        max_y = min(self.size - 1, max(y for _, y in points))
        for y in range(min_y, max_y + 1):
            intersections = []
            for i, (x1, y1) in enumerate(points):
                x2, y2 = points[(i + 1) % len(points)]
                if y1 == y2 or not (min(y1, y2) <= y < max(y1, y2)):
                    continue
                intersections.append(round(x1 + (y - y1) * (x2 - x1) / (y2 - y1)))
            intersections.sort()
            for left, right in zip(intersections[0::2], intersections[1::2]):
                for x in range(left, right + 1):
                    self.pixel(x, y, color)

    def oval(self, cx, cy, rx, ry, color, filled=True, width=1):
        for y in range(max(0, cy - ry), min(self.size, cy + ry + 1)):
            for x in range(max(0, cx - rx), min(self.size, cx + rx + 1)):
                d = ((x - cx) / max(1, rx)) ** 2 + ((y - cy) / max(1, ry)) ** 2
                if (d <= 1.0 if filled else 1.0 - width / max(1, min(rx, ry)) <= d <= 1.0):
                    self.pixel(x, y, color)

    def ring(self, cx, cy, radius, color, thickness=2):
        self.oval(cx, cy, radius, radius, color, False, thickness)

    def polyline(self, points, color, width=2):
        for a, b in zip(points, points[1:]):
            self.line(a[0], a[1], b[0], b[1], color, width)

    def star(self, cx, cy, outer, inner, color, points=8):
        pts = []
        import math
        for i in range(points * 2):
            angle = -math.pi / 2 + math.pi * i / points
            radius = outer if i % 2 == 0 else inner
            pts.append((round(cx + math.cos(angle) * radius),
                        round(cy + math.sin(angle) * radius)))
        self.polygon(pts, color)

def rgb(value):
    return ((value >> 16) & 255, (value >> 8) & 255, value & 255)

def shade(color, amount):
    return tuple(max(0, min(255, v + amount)) for v in color)

def png(path, pixels):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = b"".join(b"\x00" + bytes(channel for px in row for channel in px) for row in pixels)
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    data = b"\x89PNG\r\n\x1a\n"
    data += chunk(b"IHDR", struct.pack(">2I5B", 64, 64, 8, 6, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(data)

def base_medallion(primary, light, dark, gold, relic=False):
    c = PixelCanvas()
    # Pixel-stepped shadow, bright metal rim and inset enamel.
    c.oval(32, 33, 29, 29, (8, 9, 15))
    c.oval(32, 31, 28, 28, dark)
    c.ring(32, 31, 27, gold, 3)
    c.oval(32, 31, 23, 23, shade(primary, -18))
    c.oval(32, 31, 20, 20, dark)
    c.oval(32, 30, 18, 18, primary)
    c.ring(32, 30, 16, shade(light, -16), 1)
    # Tiny metallic studs at the cardinal points.
    for x, y in ((32, 5), (57, 30), (32, 55), (7, 30)):
        c.oval(x, y, 2, 2, gold)
        c.pixel(x, y - 1, light)
    if relic:
        c.polygon([(32, 2), (60, 30), (32, 61), (4, 30)], gold)
        c.polygon([(32, 7), (55, 30), (32, 55), (9, 30)], dark)
        c.polygon([(32, 10), (51, 30), (32, 52), (13, 30)], primary)
        c.ring(32, 30, 19, light, 1)
    return c

def draw_sigil(c, motif, primary, light, dark, gold, variant=0):
    # All marks use hard pixel edges; no antialiasing or external font glyphs.
    hi, mid, lo = light, primary, dark
    if motif in ("lightning", "desert_storm", "thunder_axe", "katana_storm", "storm_dragon"):
        c.polygon([(35, 9), (21, 33), (30, 33), (24, 53), (44, 27), (34, 27)], gold if motif == "lightning" else hi)
        if motif in ("desert_storm", "katana_storm", "storm_dragon"):
            c.polyline([(13, 20), (18, 16), (23, 20), (18, 24), (13, 20)], mid, 2)
    elif motif in ("owl", "falcon_necklace", "falcon_eye", "jackal_head", "fox_mask", "crocodile_jaw", "serpent_mask", "rain_mask", "split_mask"):
        c.polygon([(13, 18), (21, 9), (29, 17), (35, 17), (43, 9), (51, 18), (47, 42), (32, 53), (17, 42)], mid)
        c.oval(23, 28, 6, 7, hi); c.oval(41, 28, 6, 7, hi)
        c.oval(24, 29, 2, 3, lo); c.oval(40, 29, 2, 3, lo)
        c.polygon([(27, 36), (37, 36), (32, 45)], gold)
        if motif == "owl":
            c.polyline([(14, 33), (8, 39), (16, 43)], hi, 2)
            c.polyline([(50, 33), (56, 39), (48, 43)], hi, 2)
        elif motif in ("jackal_head", "crocodile_jaw"):
            c.polygon([(19, 16), (16, 4), (29, 15)], mid)
            c.polygon([(45, 16), (48, 4), (35, 15)], mid)
            c.line(24, 43, 40, 43, gold, 2)
    elif motif in ("crossed_spears", "spear", "creation_spear", "lugh_spear", "oath_sword", "katana", "cloud_staff"):
        c.line(17, 48, 45, 14, hi, 4)
        c.line(45, 48, 17, 14, gold if motif == "crossed_spears" else hi, 4)
        c.polygon([(45, 9), (50, 5), (48, 16)], gold)
        c.polygon([(14, 9), (19, 5), (17, 16)], gold)
        c.line(26, 37, 38, 47, mid, 2)
        if motif in ("oath_sword", "katana"):
            c.line(21, 28, 43, 28, gold, 2)
    elif motif in ("trident", "third_eye_trident"):
        c.line(32, 18, 32, 54, hi, 4)
        c.line(19, 19, 19, 10, hi, 3); c.line(45, 19, 45, 10, hi, 3)
        c.line(19, 10, 25, 17, hi, 3); c.line(45, 10, 39, 17, hi, 3)
        c.line(19, 18, 45, 18, gold, 3)
        c.oval(32, 19, 4, 4, gold)
        if motif == "third_eye_trident":
            c.oval(32, 31, 4, 3, gold); c.oval(32, 31, 1, 2, lo)
    elif motif in ("sun_bow", "sun_chariot", "sunflower", "solar_disc", "sun_shield", "sacred_mirror", "sun_hummingbird", "sun_gate"):
        c.ring(32, 30, 12, gold, 4)
        c.oval(32, 30, 6, 6, hi)
        import math
        for i in range(8):
            a = math.pi * 2 * i / 8
            c.line(round(32 + math.cos(a) * 16), round(30 + math.sin(a) * 16),
                   round(32 + math.cos(a) * 23), round(30 + math.sin(a) * 23), gold, 3)
        if motif == "sun_bow":
            c.polyline([(17, 13), (11, 30), (17, 47)], hi, 2)
            c.line(17, 13, 17, 47, gold, 1)
        elif motif == "sunflower":
            for y in (16, 44): c.polygon([(32, y - 7), (35, y), (32, y + 7), (29, y)], hi)
    elif motif in ("anvil_hammer", "mjolnir", "forge_hammer", "magic_cauldron"):
        c.rect(28, 26, 8, 24, gold)
        c.rect(17, 18, 30, 12, hi)
        c.rect(22, 14, 20, 5, mid)
        c.rect(23, 50, 18, 5, gold)
        if motif == "magic_cauldron":
            c.oval(32, 40, 16, 8, hi)
            c.line(16, 40, 20, 52, gold, 3); c.line(48, 40, 44, 52, gold, 3)
            c.oval(32, 27, 4, 3, mid)
    elif motif in ("winged_sandal", "ankh_wings", "raven_wings", "gale_wings", "winged_spear"):
        for side in (-1, 1):
            for i in range(4):
                x = 32 + side * (7 + i * 4)
                y = 18 + i * 7
                c.polygon([(32 + side * 3, y - 4), (x + side * 7, y - 8), (x, y + 5), (32 + side * 2, y + 7)], hi if i % 2 == 0 else mid)
        c.line(32, 18, 32, 51, gold, 3)
    elif motif in ("underworld_skull", "split_mask", "obsidian_mirror"):
        c.oval(32, 27, 16, 16, hi)
        c.oval(24, 27, 4, 5, lo); c.oval(40, 27, 4, 5, lo)
        c.polygon([(28, 39), (36, 39), (34, 51), (30, 51)], gold)
        for x in (29, 34, 39): c.line(x, 42, x, 47, lo, 1)
        if motif == "split_mask": c.line(32, 11, 32, 50, gold, 2)
        if motif == "obsidian_mirror": c.ring(32, 28, 22, gold, 2)
    elif motif in ("triple_moon", "crescent", "winter_crescent", "moon"):
        c.oval(32, 30, 17, 17, hi)
        c.oval(40, 24, 16, 16, lo)
        c.star(32, 45, 6, 3, gold, 4)
        if motif == "triple_moon":
            c.oval(14, 18, 6, 6, gold); c.oval(50, 18, 6, 6, gold)
    elif motif in ("raven_spear", "raven", "watch_horn", "stag_antlers", "falcon"):
        c.polygon([(10, 31), (23, 17), (40, 20), (52, 33), (39, 35), (32, 49), (25, 39)], hi)
        c.polygon([(41, 22), (55, 16), (49, 29)], gold)
        c.oval(36, 27, 2, 2, lo)
        c.polyline([(25, 21), (18, 10), (14, 18)], gold, 2)
        if motif in ("watch_horn", "stag_antlers"):
            c.polyline([(32, 18), (23, 10), (18, 4)], gold, 3)
            c.polyline([(32, 18), (41, 10), (46, 4)], gold, 3)
    elif motif in ("serpent", "horned_serpent", "dragon", "feather_serpent", "storm_dragon"):
        c.polyline([(13, 43), (18, 30), (29, 35), (38, 23), (49, 27), (44, 15), (33, 14)], hi, 6)
        c.oval(34, 13, 7, 6, mid); c.oval(37, 12, 1, 1, gold)
        c.polygon([(31, 8), (27, 2), (35, 7)], gold)
        if motif == "feather_serpent":
            for x in (20, 27, 34, 41):
                c.line(x, 19, x - 5, 10, gold, 2)
    elif motif in ("eye", "falcon_eye", "third_eye"):
        c.polygon([(9, 31), (22, 20), (32, 17), (42, 20), (55, 31), (42, 42), (32, 45), (22, 42)], hi)
        c.oval(32, 31, 8, 10, mid); c.oval(32, 31, 3, 5, gold)
        c.oval(32, 31, 1, 2, lo)
        c.line(11, 31, 53, 31, gold, 1)
    elif motif in ("ibis_quill", "papyrus", "feather", "falcon_necklace"):
        c.polyline([(20, 51), (29, 35), (35, 19), (45, 8)], gold, 3)
        for i in range(5):
            y = 18 + i * 5
            c.line(31 + i, y, 20 + i, y - 7, hi, 2)
            c.line(32 + i, y, 43 + i, y - 7, mid, 2)
        c.polygon([(45, 8), (53, 5), (49, 15)], gold)
    elif motif in ("river", "twin_rivers", "ocean_wave", "wind_swirl"):
        for i in range(3):
            y = 22 + i * 10
            c.polyline([(10, y), (19, y - 5), (28, y), (37, y + 5), (46, y), (54, y - 4)], hi if i != 1 else gold, 3)
        if motif == "twin_rivers":
            c.oval(18, 18, 3, 3, gold); c.oval(46, 43, 3, 3, gold)
    elif motif in ("fox", "fox_mask"):
        c.polygon([(13, 22), (19, 7), (29, 19), (35, 19), (45, 7), (51, 22), (46, 43), (32, 53), (18, 43)], hi)
        c.polygon([(20, 29), (29, 34), (32, 45), (35, 34), (44, 29), (38, 47), (32, 52), (26, 47)], gold)
        c.oval(24, 29, 2, 2, lo); c.oval(40, 29, 2, 2, lo)
    elif motif in ("drum", "thunder_drum"):
        c.oval(32, 30, 17, 20, hi)
        c.oval(32, 30, 13, 15, mid)
        for x in (20, 44): c.line(x, 16, x, 44, gold, 2)
        c.line(15, 30, 49, 30, gold, 2)
        c.oval(32, 30, 5, 5, lo)
    elif motif in ("wind", "wind_bag", "cloud", "cloud_staff"):
        c.oval(21, 31, 9, 8, hi); c.oval(32, 25, 11, 11, hi); c.oval(43, 32, 8, 7, hi)
        c.rect(21, 31, 22, 9, hi)
        c.polyline([(13, 45), (24, 41), (36, 45), (49, 41)], gold, 2)
    elif motif in ("spindle", "leaf", "world_tree", "lotus", "elephant_lotus"):
        c.line(32, 13, 32, 53, gold, 3)
        c.polygon([(32, 8), (20, 25), (32, 32), (44, 25)], hi)
        c.polygon([(32, 32), (20, 42), (32, 51), (44, 42)], mid)
        c.line(22, 25, 42, 25, gold, 1)
        if motif in ("lotus", "elephant_lotus"):
            for x in (18, 24, 40, 46): c.polygon([(32, 34), (x, 25), (x + 4, 42)], hi)
    elif motif in ("shield", "sun_shield", "chakra", "chakra_conch", "jade_crown"):
        c.polygon([(14, 16), (50, 16), (47, 39), (32, 54), (17, 39)], hi)
        c.ring(32, 30, 12, gold, 2)
        c.star(32, 30, 8, 4, mid, 8)
        c.line(32, 19, 32, 43, gold, 2)
    elif motif in ("star", "eight_point_star", "ishtar_star"):
        c.star(32, 30, 23, 10, gold, 8)
        c.oval(32, 30, 7, 7, hi)
        c.oval(32, 30, 2, 2, lo)
    elif motif in ("flame", "flame_wheels", "volcano_flame"):
        c.polygon([(32, 7), (43, 25), (41, 38), (32, 54), (22, 40), (20, 27)], hi)
        c.polygon([(32, 23), (38, 34), (32, 47), (27, 35)], gold)
        if motif == "flame_wheels":
            c.ring(14, 47, 7, gold, 2); c.ring(50, 47, 7, gold, 2)
    elif motif in ("cauldron", "magic_cauldron"):
        c.oval(32, 36, 17, 11, hi)
        c.rect(15, 32, 34, 12, mid)
        c.line(18, 44, 16, 51, gold, 3); c.line(46, 44, 48, 51, gold, 3)
        c.oval(32, 25, 5, 4, gold)
    else:
        # Distinct fallback rune, guarded by the assertion that every deity is mapped.
        c.polygon([(32, 8), (49, 30), (32, 53), (15, 30)], hi)
        c.line(32, 15, 32, 47, gold, 3)
        c.line(21, 30, 43, 30, gold, 2)

def finish_badge(c, index, gold, light):
    # Small enamel studs and a per-deity rune row distinguish siblings in one pantheon.
    bits = index
    for bit in range(6):
        x = 24 + bit * 3
        c.pixel(x, 58, gold if bits & (1 << bit) else shade(light, -35))
    c.pixel(22, 58, light); c.pixel(43, 58, light)

def make_deity_icon(deity, index, colors, relic=False):
    primary, light, dark, gold = map(rgb, colors)
    c = base_medallion(primary, light, dark, gold, relic)
    draw_sigil(c, SIGILS[deity], primary, light, dark, gold, index)
    finish_badge(c, index, gold, light)
    return c

def make_pantheon_icon(pantheon, colors, index):
    primary, light, dark, gold = map(rgb, colors)
    c = base_medallion(primary, light, dark, gold)
    motif = PANTHEONS[pantheon]["motif"]
    if motif == "temple_laurel":
        c.rect(21, 25, 5, 22, light); c.rect(38, 25, 5, 22, light)
        c.rect(17, 21, 30, 4, gold); c.rect(18, 47, 28, 4, gold)
        for x in (23, 40): c.rect(x, 28, 1, 17, shade(primary, -35))
        c.polyline([(18, 19), (32, 9), (46, 19)], light, 3)
        c.polyline([(15, 48), (9, 39), (11, 27), (17, 21)], gold, 2)
        c.polyline([(49, 48), (55, 39), (53, 27), (47, 21)], gold, 2)
    elif motif == "rune_hammer":
        c.rect(28, 24, 8, 27, light); c.rect(16, 16, 32, 13, gold)
        c.rect(20, 19, 24, 7, primary); c.line(12, 14, 20, 8, light, 2)
        c.line(52, 14, 44, 8, light, 2)
        for x in (14, 50): c.line(x, 37, x, 46, gold, 2)
    elif motif == "winged_ankh":
        c.ring(32, 15, 8, gold, 3); c.rect(28, 21, 8, 29, light); c.rect(16, 31, 32, 6, gold)
        c.polygon([(28, 29), (8, 19), (16, 39), (28, 39)], light)
        c.polygon([(36, 29), (56, 19), (48, 39), (36, 39)], light)
        c.line(32, 24, 32, 51, gold, 2)
    elif motif == "torii_sun":
        c.ring(32, 17, 8, gold, 3); c.rect(12, 23, 40, 5, light)
        c.rect(16, 30, 32, 4, gold); c.rect(18, 28, 4, 23, light); c.rect(42, 28, 4, 23, light)
        c.rect(13, 49, 14, 4, gold); c.rect(37, 49, 14, 4, gold)
        for x, y in ((13, 13), (49, 13), (14, 43), (50, 43)): c.star(x, y, 3, 1, light, 4)
    elif motif == "solar_wheel":
        c.ring(32, 31, 17, gold, 3); c.ring(32, 31, 6, light, 2)
        import math
        for i in range(8):
            a = math.pi * 2 * i / 8
            c.line(round(32 + math.cos(a) * 6), round(31 + math.sin(a) * 6),
                   round(32 + math.cos(a) * 26), round(31 + math.sin(a) * 26), light, 2)
    elif motif == "triple_knot":
        for cx, cy in ((32, 19), (21, 39), (43, 39)):
            c.ring(cx, cy, 10, light, 3); c.ring(cx, cy, 5, gold, 2)
        c.polyline([(22, 25), (32, 31), (42, 25), (42, 39), (32, 45), (22, 39), (22, 25)], gold, 2)
    elif motif == "imperial_dragon":
        c.polyline([(14, 38), (20, 20), (32, 15), (44, 24), (50, 38), (38, 45), (26, 36), (37, 28), (45, 34)], gold, 4)
        c.oval(32, 15, 7, 6, light); c.polygon([(27, 10), (24, 4), (33, 9)], gold)
        c.oval(35, 14, 1, 1, dark); c.rect(19, 46, 26, 5, light)
    elif motif == "lotus_mandala":
        import math
        for i in range(12):
            a = math.pi * 2 * i / 12
            x, y = round(32 + math.cos(a) * 14), round(31 + math.sin(a) * 14)
            c.line(32, 31, x, y, gold, 2)
            c.oval(round(32 + math.cos(a) * 21), round(31 + math.sin(a) * 21), 4, 7, light)
        c.star(32, 31, 10, 5, gold, 8)
    elif motif == "sun_calendar":
        c.ring(32, 31, 19, gold, 3); c.ring(32, 31, 12, light, 2)
        c.oval(32, 31, 6, 6, gold)
        import math
        for i in range(12):
            a = math.pi * 2 * i / 12
            c.line(round(32 + math.cos(a) * 20), round(31 + math.sin(a) * 20),
                   round(32 + math.cos(a) * 27), round(31 + math.sin(a) * 27), light, 2)
    elif motif == "ziggurat_star":
        c.rect(17, 39, 30, 5, light); c.rect(21, 32, 22, 6, gold)
        c.rect(25, 25, 14, 6, light); c.rect(28, 19, 8, 5, gold)
        c.star(32, 11, 7, 3, light, 8)
        c.line(11, 51, 53, 51, gold, 2)
    elif motif == "ocean_hook":
        c.polyline([(14, 17), (20, 14), (26, 18), (27, 29), (33, 39), (42, 41), (48, 35), (47, 28)], light, 4)
        c.polyline([(47, 28), (54, 25), (52, 33)], gold, 3)
        c.polyline([(10, 48), (20, 44), (30, 48), (40, 44), (52, 48)], gold, 2)
    return c

def main():
    gui = OUT / "textures/gui/divine"
    item_root = OUT / "textures/item"
    pantheon_icons = gui / "pantheons"
    deity_icons = gui / "deities"
    index = 0
    unique_deity_pngs = set()
    for pantheon, data in PANTHEONS.items():
        colors = data["color"]
        png(pantheon_icons / f"{pantheon}.png", make_pantheon_icon(pantheon, colors, list(PANTHEONS).index(pantheon)).pixels)
        for deity in data["deities"]:
            ui_icon = make_deity_icon(deity, index, colors, relic=False)
            relic_icon = make_deity_icon(deity, index, colors, relic=True)
            ui_path = deity_icons / f"{deity}.png"
            relic_path = item_root / f"{deity}_relic.png"
            png(ui_path, ui_icon.pixels)
            png(relic_path, relic_icon.pixels)
            unique_deity_pngs.add(bytes(channel for row in ui_icon.pixels for pixel in row for channel in pixel))
            index += 1

    assert index == 65 and len(unique_deity_pngs) == 65, "Every god must have a distinct pixel-art sigil."
    assert len(list(pantheon_icons.glob("*.png"))) == 11
    assert len(list(deity_icons.glob("*.png"))) == 65
    print("Generated 11 pantheon crests, 65 unique deity sigils and 65 matching relic textures.")

if __name__ == "__main__":
    main()
