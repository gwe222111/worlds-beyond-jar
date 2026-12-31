#!/usr/bin/env python3
"""Generate tiny original pixel-art sprites for the Explorer Atlas particles."""
from pathlib import Path
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build/generated/atlas-particles/assets/worldsbeyond/textures/particle"

def canvas():
    return [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]

def put(pixels, x, y, rgba):
    if 0 <= x < 16 and 0 <= y < 16:
        pixels[y][x] = rgba

def polygon(pixels, points, rgba):
    min_y = max(0, min(y for _, y in points))
    max_y = min(15, max(y for _, y in points))
    for y in range(min_y, max_y + 1):
        crosses = []
        for i, (x1, y1) in enumerate(points):
            x2, y2 = points[(i + 1) % len(points)]
            if y1 == y2 or not (min(y1, y2) <= y < max(y1, y2)):
                continue
            crosses.append(round(x1 + (y - y1) * (x2 - x1) / (y2 - y1)))
        crosses.sort()
        for left, right in zip(crosses[::2], crosses[1::2]):
            for x in range(left, right + 1):
                put(pixels, x, y, rgba)

def write_png(path, pixels):
    raw = b"".join(b"\x00" + bytes(ch for pixel in row for ch in pixel) for row in pixels)
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    data = b"\x89PNG\r\n\x1a\n"
    data += chunk(b"IHDR", struct.pack(">2I5B", 16, 16, 8, 6, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)

def make_dust():
    p = canvas()
    gold = (255, 202, 92, 255)
    pale = (255, 239, 177, 235)
    put(p, 7, 2, pale); put(p, 6, 3, gold); put(p, 7, 3, gold); put(p, 8, 3, gold)
    put(p, 5, 4, gold); put(p, 6, 4, pale); put(p, 7, 4, pale); put(p, 8, 4, gold); put(p, 9, 4, gold)
    put(p, 6, 5, gold); put(p, 7, 5, gold); put(p, 8, 5, gold)
    put(p, 7, 6, gold)
    put(p, 3, 10, (255, 222, 139, 210)); put(p, 4, 10, (255, 202, 92, 210))
    put(p, 11, 7, (255, 232, 161, 220)); put(p, 12, 7, (255, 202, 92, 210))
    return p

def make_page():
    p = canvas()
    outline = (83, 55, 33, 255)
    paper = (236, 218, 174, 255)
    light = (255, 244, 205, 255)
    shadow = (184, 145, 90, 255)
    polygon(p, [(4, 2), (12, 4), (11, 14), (3, 12)], outline)
    polygon(p, [(5, 3), (11, 5), (10, 13), (4, 11)], paper)
    put(p, 5, 4, light); put(p, 6, 4, light); put(p, 7, 5, light)
    for y in (7, 9, 11):
        put(p, 5, y, shadow); put(p, 6, y, shadow); put(p, 7, y, shadow)
    put(p, 9, 12, (140, 101, 57, 255)); put(p, 10, 13, (140, 101, 57, 255))
    return p

def make_sparkle():
    p = canvas()
    outline = (133, 87, 30, 255)
    gold = (255, 202, 72, 255)
    pale = (255, 245, 180, 255)
    polygon(p, [(8, 1), (10, 6), (15, 8), (10, 10), (8, 15), (6, 10), (1, 8), (6, 6)], outline)
    polygon(p, [(8, 3), (9, 7), (13, 8), (9, 9), (8, 13), (7, 9), (3, 8), (7, 7)], gold)
    put(p, 8, 6, pale); put(p, 8, 7, pale); put(p, 7, 8, pale); put(p, 8, 8, pale)
    put(p, 4, 3, pale); put(p, 12, 12, pale)
    return p

def main():
    OUT.mkdir(parents=True, exist_ok=True)
    write_png(OUT / "atlas_dust.png", make_dust())
    write_png(OUT / "atlas_page.png", make_page())
    write_png(OUT / "atlas_sparkle.png", make_sparkle())
    print("Generated 3 Atlas particle sprites (16x16).")

if __name__ == "__main__":
    main()
