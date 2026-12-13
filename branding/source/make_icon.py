"""Draws the Barely Heard icon as 32x32 pixel art and writes it at several sizes.

Run from the repository root: python branding/source/make_icon.py
"""
import math
from pathlib import Path

from PIL import Image

N = 32
OUT = Path(__file__).resolve().parent.parent / "icon"

BG = (24, 22, 38)
BG_EDGE = (46, 42, 70)
BG_TOP = (58, 54, 88)
CYAN = (46, 196, 214)
CYAN_HI = (180, 246, 255)
CYAN_LO = (27, 127, 149)
CYAN_DIM = (30, 86, 108)
METAL = (169, 164, 200)
METAL_HI = (244, 242, 255)
METAL_LO = (103, 97, 138)
INK = (8, 7, 15)

px = [[None] * N for _ in range(N)]


def put(x, y, c):
    if 0 <= x < N and 0 <= y < N:
        px[y][x] = c


# Background tile with stepped rounded corners and a beveled edge.
R = 4
for y in range(N):
    for x in range(N):
        cx = min(max(x, R - 0.5), N - R - 0.5)
        cy = min(max(y, R - 0.5), N - R - 0.5)
        if math.hypot(x - cx, y - cy) <= R:
            px[y][x] = BG
edges = [(x, y) for y in range(N) for x in range(N) if px[y][x] and any(
    not (0 <= x + dx < N and 0 <= y + dy < N) or px[y + dy][x + dx] is None
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
for x, y in edges:
    px[y][x] = BG_TOP if y < N // 2 else BG_EDGE

# Speaker: box and flaring cone, outlined, lit from above.
speaker = set()
for y in range(12, 20):
    speaker.update((x, y) for x in range(4, 8))
for i, x in enumerate(range(8, 14)):
    speaker.update((x, y) for y in range(12 - i, 20 + i))
for x, y in speaker:
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            put(x + dx, y + dy + 1, INK)
for x, y in speaker:
    top = (x, y - 1) not in speaker
    bottom = (x, y + 1) not in speaker
    put(x, y, METAL_HI if top else METAL_LO if bottom or x == 7 else METAL)

# Three sound waves, each fainter and more broken than the last.
CX, CY = 13.0, 16.0
for radius, color, gap in ((4.5, CYAN_HI, 0), (9.0, CYAN, 0), (13.5, CYAN_DIM, 1)):
    for y in range(3, N - 3):
        for x in range(15, N - 2):
            dx, dy = x + 0.5 - CX, y + 0.5 - CY
            d = math.hypot(dx, dy)
            angle = math.degrees(math.atan2(dy, dx))
            if abs(d - radius) <= 0.95 and abs(angle) <= 52:
                if gap and int((angle + 52) / 13) % 2:
                    continue
                put(x, y, color)

OUT.mkdir(parents=True, exist_ok=True)
base = Image.new("RGBA", (N, N), (0, 0, 0, 0))
for y in range(N):
    for x in range(N):
        if px[y][x]:
            base.putpixel((x, y), px[y][x] + (255,))
for size in (32, 128, 256, 512, 1024):
    base.resize((size, size), Image.NEAREST).save(OUT / f"icon_{size}.png")

rects = []
for y in range(N):
    x = 0
    while x < N:
        c, start = px[y][x], x
        while x < N and px[y][x] == c:
            x += 1
        if c:
            rects.append(f'<rect x="{start}" y="{y}" width="{x - start}" height="1" fill="#{bytes(c).hex()}"/>')
(OUT / "icon.svg").write_text(
    f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {N} {N}" shape-rendering="crispEdges">\n'
    + "\n".join(rects) + "\n</svg>\n", encoding="utf-8")
