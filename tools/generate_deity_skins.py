#!/usr/bin/env python3
"""Generate deterministic 64x64 Minecraft player skins for all Worlds Beyond deities.
Uses only Python's standard library so it also runs in a clean CI environment.
"""
from pathlib import Path
import struct
import zlib

OUT = Path(__file__).resolve().parents[1] / "build/generated/deity-skins/assets/worldsbeyond/textures/entity/deities"
DEITIES = [
    "zeus","athena","ares","poseidon","apollo","hephaestus","hermes","hades","hecate",
    "odin","thor","freya","tyr","heimdall","loki","baldr","hel",
    "ra","anubis","isis","set","horus","thoth","hathor","sobek",
    "amaterasu","susanoo","tsukuyomi","izanagi","izanami","inari","raijin","fuujin",
    "perun","veles","mokosh","svarog","dazhbog","stribog","mara","yarilo",
    "dagda","morrigan","lugh","cernunnos",
    "jade_emperor","nezha","dragon_king","sun_wukong",
    "shiva","vishnu","durga","ganesha",
    "quetzalcoatl","huitzilopochtli","tezcatlipoca","tlaloc",
    "marduk","ishtar","enki","shamash",
    "maui","pele","tangaroa","tane",
]
PALETTES = [
    (0xD6B66C,0x263B68,0xF5E3B0),(0xB8B8C0,0x344D78,0xE7D7A5),(0xA83B32,0x4A2026,0xE9A64C),
    (0x267E9B,0x173B63,0xB5E5E8),(0xE6C45B,0xF4E7B5,0xB65A35),(0x59616B,0x8B3F25,0xE8A34A),
    (0xB9A16B,0x3B806D,0xF0D88B),(0x34304A,0x171725,0x8D6A9E),(0x453A70,0x241C3F,0xB99AE8),
    (0xA6A7B4,0x29354A,0xE5D5A2),(0x477DAD,0x263B61,0xD7E9F5),(0xB77B9C,0x573D68,0xE8D0A8),
    (0x8B929B,0x34404D,0xD9C6A0),(0xC5C9CE,0x526B7C,0xF2E5C5),(0x67508D,0x2C2548,0xA9D06B),
    (0xE8DDBB,0x8A9B9B,0xF7F1DC),(0x6E657A,0x302B3D,0xB7A5C8),
    (0xD69B32,0x8A4B20,0xFFF0A0),(0x39343B,0x17191E,0xD6B76C),(0xE4D7B5,0x4E7B91,0xF5E9CE),
    (0x8C5138,0x3D2B32,0xD49B5B),(0xC8A64D,0x315A83,0xF2DE9A),(0x6E83A5,0x293B59,0xD5DFF0),
    (0xC58B9B,0x684B66,0xF3D5C9),(0x547C54,0x283F35,0xC6D18A),
    (0xE9C75B,0xA94339,0xFFF2B0),(0x4E7892,0x243B54,0xB9DCE6),(0x343B65,0x20243D,0xB6C5E8),
    (0xD6C19A,0x7B5142,0xF4E8D0),(0x6B4A61,0x302438,0xC6A9C0),(0xD7A84A,0x8B4E2F,0xF7E5A5),
    (0x574A86,0x292344,0xC6B5F2),(0x7CA6B5,0x344B69,0xD6EDF0),
    (0xB77B35,0x4A3424,0xF0D18A),(0x54765B,0x293C32,0xC5D49A),(0xA78B65,0x51433C,0xE6D6B4),
    (0x9B4E2E,0x49302A,0xF0B45C),(0xD7A64B,0x8A5C2C,0xF8E6A4),(0x6D9A9A,0x314D56,0xC4E4D9),
    (0x63536E,0x30263B,0xBFA6CE),(0xC99A45,0x6A3F2B,0xF4D88C),
    (0x9B7848,0x354A35,0xD7C38B),(0x553F58,0x282333,0xC58A9B),(0xC6A34D,0x344C76,0xF0E0A2),
    (0x785C3C,0x354A32,0xD7C28A),
    (0xD6C36A,0x4B5B91,0xF7EFC4),(0xD74C35,0x354B80,0xF6C45C),(0x397D9B,0x203D5D,0xB6E3E8),
    (0xB87835,0x6C3D2D,0xF1D18A),
    (0x526B9A,0x262E4B,0xC7D5EF),(0x3D8C78,0x264A55,0xD8E9C8),(0xB94B42,0x542B37,0xF0C27B),
    (0xD4B65B,0x496C8B,0xF5E7B5),
    (0x53A7A0,0x23545A,0xD4E8D1),(0xD0A34A,0x8B3D2F,0xF6D88A),(0x373D6B,0x191D38,0xA9B3D8),
    (0x4E87A0,0x25445D,0xC5E5E8),
    (0xB28A4D,0x34435F,0xEAD9A7),(0xB65D65,0x4B283B,0xF0C18C),(0x4E8C9A,0x273F56,0xC9E4DF),
    (0xD5A64E,0x6A4A2D,0xF7E5A5),
    (0xB77B3B,0x4C392D,0xE8C98D),(0xC85B35,0x5C2926,0xF8C36A),(0x347D91,0x203F59,0xC4E6E8),
    (0x5B8A4A,0x294936,0xD2E5A5),
]
assert len(DEITIES) == len(PALETTES) == 65

def png(path, pixels):
    raw = b"".join(b"\x00" + bytes(sum((list(px) for px in row), [])) for row in pixels)
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n"
    data += chunk(b"IHDR", struct.pack(">2I5B",64,64,8,6,0,0,0))
    data += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(data)

def make_skin(index, colors):
    skin, cloth, accent = colors

    def shade(color, amount):
        channels = [max(0, min(255, ((color >> shift) & 255) + amount))
                    for shift in (16, 8, 0)]
        return (channels[0] << 16) | (channels[1] << 8) | channels[2]

    shadow = shade(cloth, -38)
    light = shade(cloth, 28)
    gold_shadow = shade(accent, -42)
    gold_light = shade(accent, 24)
    skin_shadow = shade(skin, -24)
    hair = shade(cloth, -18)
    p = [[((skin >> 16) & 255, (skin >> 8) & 255, skin & 255, 255)
          for _ in range(64)] for _ in range(64)]

    def rect(x, y, w, h, color):
        rgb = ((color >> 16) & 255, (color >> 8) & 255, color & 255, 255)
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                p[yy][xx] = rgb

    def pixel(x, y, color):
        rect(x, y, 1, 1, color)

    # Face and hair.
    rect(8, 8, 8, 8, skin)
    rect(8, 8, 8, 2, hair)
    rect(8, 10, 1, 5, hair)
    rect(15, 10, 1, 5, hair)
    rect(10, 12, 1, 1, 0x24212A)
    rect(13, 12, 1, 1, 0x24212A)
    pixel(11, 14, skin_shadow)
    rect(11, 15, 2, 1, gold_shadow)
    rect(8, 0, 8, 8, cloth)
    rect(0, 8, 8, 8, hair)
    rect(16, 8, 8, 8, cloth)
    rect(24, 8, 8, 8, hair)
    rect(8, 16, 8, 8, shadow)
    # Crown/hood details on the outer head layer.
    rect(40, 0, 8, 8, shadow)
    rect(40, 0, 8, 2, accent)
    rect(42 + index % 3, 2, 2, 3, gold_light)
    rect(32, 8, 8, 8, cloth)
    rect(32, 8, 8, 2, accent)

    # Robe/tunic with collar, shaded sides, belt and central emblem.
    rect(20, 20, 8, 12, cloth)
    rect(16, 20, 4, 12, shadow)
    rect(28, 20, 4, 12, shadow)
    rect(20, 16, 8, 4, light)
    rect(20, 20, 1, 12, gold_shadow)
    rect(27, 20, 1, 12, gold_shadow)
    rect(21, 20, 6, 2, accent)
    rect(21, 27, 6, 1, shadow)
    rect(20, 28, 8, 2, gold_shadow)
    rect(20, 29, 8, 1, accent)
    rect(23, 23, 2, 3, gold_light)
    pixel(24, 24, accent)
    rect(32, 20, 8, 12, shadow)
    rect(32, 20, 8, 2, accent)
    rect(16, 32, 4, 12, cloth)
    rect(20, 32, 8, 4, accent)
    rect(28, 32, 4, 12, cloth)

    # Sleeves, cuffs and shoulder trim.
    for x in (44, 36):
        rect(x, 20, 4, 12, cloth)
        rect(x, 20, 1, 12, shadow)
        rect(x + 3, 20, 1, 12, light)
        rect(x, 28, 4, 2, gold_shadow)
        rect(x, 29, 4, 1, accent)
        rect(x, 16, 4, 4, accent)
    rect(40, 20, 4, 12, shadow)
    rect(48, 20, 4, 12, shadow)
    rect(52, 20, 4, 12, cloth)
    rect(40, 16, 4, 4, cloth)
    rect(48, 16, 4, 4, cloth)

    # Trousers/robe panels, boots and decorative hems.
    rect(4, 20, 4, 12, cloth)
    rect(0, 20, 4, 12, shadow)
    rect(8, 20, 4, 12, light)
    rect(20, 52, 4, 12, cloth)
    rect(16, 52, 4, 12, shadow)
    rect(24, 52, 4, 12, light)
    rect(0, 29, 12, 2, accent)
    rect(16, 61, 12, 2, gold_shadow)
    rect(20, 61, 4, 2, accent)
    rect(4, 32, 4, 4, shadow)
    rect(20, 48, 4, 4, shadow)

    # Fine, restrained motifs unique to each deity.
    motif = index % 5
    for yy in (22, 24, 26):
        pixel(22 + ((yy + motif) % 3), yy, gold_light)
    for yy in (23, 25, 27):
        pixel(25 - ((yy + motif) % 2), yy, accent)
    rect(16, 36, 4, 2, accent)
    rect(28, 36, 4, 2, accent)
    rect(20, 36, 8, 2, gold_shadow)
    rect(20, 37, 8, 1, accent)
    return p

OUT.mkdir(parents=True, exist_ok=True)
for i, (deity, palette) in enumerate(zip(DEITIES, PALETTES)):
    png(OUT / f"{deity}.png", make_skin(i, palette))
print(f"Generated {len(DEITIES)} deity skins in {OUT}")
