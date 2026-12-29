#!/usr/bin/env python3
"""Generate the leather-and-gold icon for the Worlds Beyond Curios cloak slot."""
from pathlib import Path
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build/generated/cloak-slot-icon/assets/worldsbeyond/textures/slot/cloak.png"
SIZE = 32
PIXELS = [[(0, 0, 0, 0) for _ in range(SIZE)] for _ in range(SIZE)]

DARK = (30, 20, 17, 255)
LEATHER = (104, 60, 36, 255)
LIGHT = (167, 112, 62, 255)
GOLD = (218, 174, 91, 255)
PARCHMENT = (239, 211, 157, 255)

def put(x, y, color):
    if 0 <= x < SIZE and 0 <= y < SIZE:
        PIXELS[y][x] = color

def line(x0, y0, x1, y1, color):
    dx = abs(x1 - x0)
    dy = -abs(y1 - y0)
    sx = 1 if x0 < x1 else -1
    sy = 1 if y0 < y1 else -1
    err = dx + dy
    while True:
        put(x0, y0, color)
        if x0 == x1 and y0 == y1:
            break
        twice = 2 * err
        if twice >= dy:
            err += dy
            x0 += sx
        if twice <= dx:
            err += dx
            y0 += sy

# Hood / shoulder silhouette.
for y in range(5, 28):
    half = 4 + (y - 5) // 5
    for x in range(16 - half - 1, 16 + half + 2):
        put(x, y, DARK)
    for x in range(16 - half, 16 + half + 1):
        put(x, y, LEATHER if x < 16 else LIGHT)

# Folded hood and central seam.
for y in range(6, 14):
    put(16, y, GOLD)
line(11, 12, 16, 5, PARCHMENT)
line(16, 5, 21, 12, PARCHMENT)
line(10, 15, 22, 15, GOLD)
line(11, 22, 21, 22, GOLD)
line(13, 26, 19, 26, PARCHMENT)

# Small clasp and hanging hem.
for x, y in ((15, 16), (16, 16), (15, 17), (16, 17)):
    put(x, y, PARCHMENT)
line(8, 24, 12, 28, GOLD)
line(24, 24, 20, 28, GOLD)

def chunk(tag, data):
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

raw = b"".join(b"\x00" + bytes(channel for pixel in row for channel in pixel) for row in PIXELS)
png = b"\x89PNG\r\n\x1a\n"
png += chunk(b"IHDR", struct.pack(">2I5B", SIZE, SIZE, 8, 6, 0, 0, 0))
png += chunk(b"IDAT", zlib.compress(raw, 9))
png += chunk(b"IEND", b"")
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_bytes(png)
print(f"Generated Curios cloak slot icon: {OUT}")
