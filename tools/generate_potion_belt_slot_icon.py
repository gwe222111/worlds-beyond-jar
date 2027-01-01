#!/usr/bin/env python3
"""Generate a small transparent potion-vial icon for the Worlds Beyond Curios slot."""
from pathlib import Path
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build/generated/potion-belt-slot-icon/assets/worldsbeyond/textures/slot/potion_belt.png"
SIZE = 32
PIXELS = [[(0, 0, 0, 0) for _ in range(SIZE)] for _ in range(SIZE)]

DARK = (30, 20, 17, 255)
LEATHER = (104, 60, 36, 255)
GOLD = (218, 174, 91, 255)
GLASS = (226, 218, 188, 255)
PURPLE = (130, 77, 177, 255)
BLUE = (66, 146, 196, 255)
RED = (190, 65, 69, 255)

def put(x, y, color):
    if 0 <= x < SIZE and 0 <= y < SIZE:
        PIXELS[y][x] = color

def rect(x0, y0, x1, y1, color):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(x, y, color)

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

# A reinforced leather belt and gold clasp.
rect(3, 21, 28, 26, DARK)
rect(4, 22, 27, 24, LEATHER)
rect(14, 21, 18, 26, GOLD)
rect(15, 22, 17, 24, GLASS)

def vial(cx, liquid):
    # neck, shoulders, body outline
    rect(cx - 2, 3, cx + 2, 6, DARK)
    rect(cx - 1, 2, cx + 1, 3, GOLD)
    for y, half in ((7, 3), (8, 4), (9, 4), (10, 4), (11, 4), (12, 4), (13, 3), (14, 2)):
        rect(cx - half - 1, y, cx - half - 1, y, DARK)
        rect(cx + half + 1, y, cx + half + 1, y, DARK)
        for x in range(cx - half, cx + half + 1):
            put(x, y, GLASS if x == cx - half else liquid)
    rect(cx - 2, 15, cx + 2, 15, DARK)
    put(cx - 2, 8, GLASS)
    put(cx - 1, 7, GLASS)

vial(8, PURPLE)
vial(16, BLUE)
vial(24, RED)

# Gold stitch and a few bright rivets.
line(5, 27, 12, 27, GOLD)
line(20, 27, 27, 27, GOLD)
for x in (4, 11, 21, 28):
    put(x, 23, GLASS)

def chunk(tag, data):
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

raw = b"".join(b"\x00" + bytes(channel for pixel in row for channel in pixel) for row in PIXELS)
png = b"\x89PNG\r\n\x1a\n"
png += chunk(b"IHDR", struct.pack(">2I5B", SIZE, SIZE, 8, 6, 0, 0, 0))
png += chunk(b"IDAT", zlib.compress(raw, 9))
png += chunk(b"IEND", b"")
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_bytes(png)
print(f"Generated Curios potion belt slot icon: {OUT}")
