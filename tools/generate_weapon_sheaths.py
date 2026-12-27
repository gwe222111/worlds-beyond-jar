#!/usr/bin/env python3
"""Generate the generic 2D sheath item and back-rig textures."""
from pathlib import Path
import json
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build/generated/weapon-sheaths"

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


def main():
    assets = OUT / "assets/worldsbeyond"
    styles = ("sword", "greatsword", "katana", "dagger", "polearm", "trident", "axe", "bow")
    for style in styles:
        write_png(assets / f"textures/entity/weapon_sheath_{style}.png", weapon_sheath_icon(style))

    # A universal inventory icon and fallback entity texture.
    default_texture = weapon_sheath_icon("sword")
    write_png(assets / "textures/item/weapon_sheath.png", default_texture)
    write_png(assets / "textures/entity/weapon_sheath.png", default_texture)

    model_file = assets / "models/item/weapon_sheath.json"
    model_file.parent.mkdir(parents=True, exist_ok=True)
    model_file.write_text(json.dumps({
        "parent": "item/generated",
        "textures": {"layer0": "worldsbeyond:item/weapon_sheath"}
    }, indent=2) + "\\n", encoding="utf-8")

    expected = [assets / f"textures/entity/weapon_sheath_{style}.png" for style in styles]
    expected += [assets / "textures/item/weapon_sheath.png", assets / "textures/entity/weapon_sheath.png"]
    for path in expected:
        with path.open("rb") as image_file:
            header = image_file.read(24)
        if len(header) != 24 or header[:8] != b"\\x89PNG\\r\\n\\x1a\\n" or header[12:16] != b"IHDR":
            raise SystemExit(f"Invalid generated sheath PNG: {path}")
        width, height = struct.unpack(">2I", header[16:24])
        if (width, height) != (64, 64):
            raise SystemExit(f"{path.name} must be 64x64, got {width}x{height}")

    print(f"Generated {len(styles)} generic sheath rigs and the inventory item model.")

if __name__ == "__main__":
    main()
