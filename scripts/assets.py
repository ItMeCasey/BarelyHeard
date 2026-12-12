"""Draws the mod's original textures and writes its JSON assets, data and translations."""
import json
import math
import pathlib
import shutil

from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "common/src/main/resources"
ASSETS = RES / "assets/barelyheard"

KINDS = ["footsteps", "hostile", "friendly", "players", "explosion", "container", "blocks", "liquid",
         "projectile", "vehicle", "weather", "ambient", "other"]
TRIM = {1: (232, 232, 232), 2: (216, 216, 216), 3: (250, 206, 66), 4: (86, 222, 214), 5: (138, 92, 150)}
TRIM[1] = (176, 122, 72)
EN = {
    "gui.barelyheard.title": "Barely Heard", "gui.barelyheard.visualizer": "Visualizer",
    "gui.barelyheard.volume": "Volume", "gui.barelyheard.reset": "Reset", "gui.barelyheard.scope": "Scope",
    "gui.barelyheard.effects": "Effects", "gui.barelyheard.strength": "Strength", "gui.barelyheard.now": "Here: %s",
    "gui.barelyheard.place.room": "Room",
    "gui.barelyheard.place.padded_room": "Padded room",
    "gui.barelyheard.place.hall": "Hall",
    "gui.barelyheard.place.cave": "Cave",
    "gui.barelyheard.place.cavern": "Cavern",
    "gui.barelyheard.place.deep_dark": "Deep dark",
    "gui.barelyheard.place.canyon": "Ravine",
    "gui.barelyheard.place.mountains": "Mountains",
    "gui.barelyheard.place.forest": "Forest",
    "gui.barelyheard.place.snow": "Snow",
    "gui.barelyheard.place.powder_snow": "Powder snow",
    "gui.barelyheard.place.nether": "Nether",
    "gui.barelyheard.place.end": "The End",
    "gui.barelyheard.place.underwater": "Underwater",
    "gui.barelyheard.place.lava": "Lava",
    "gui.barelyheard.place.open": "Open air",
    "gui.barelyheard.range": "Show range", "gui.barelyheard.mute": "Mute", "gui.barelyheard.unmute": "Unmute", "gui.barelyheard.radius": "Radius: %s", "gui.barelyheard.place": "Position",
    "gui.barelyheard.color": "Color", "gui.barelyheard.show": "Show", "gui.barelyheard.muted": "Muted: %s",
    "gui.barelyheard.tab.recent": "Recent", "gui.barelyheard.tab.sounds": "Sounds",
    "gui.barelyheard.tab.groups": "Groups", "gui.barelyheard.tab.mods": "Mods",
    "gui.barelyheard.tab.general": "General", "gui.barelyheard.tab.types": "Types",
    "gui.barelyheard.tab.rules": "Sounds",
    "gui.barelyheard.mode.default": "Default", "gui.barelyheard.mode.always": "Always",
    "gui.barelyheard.mode.never": "Never",
    "gui.barelyheard.show.enabled": "Visualizer", "gui.barelyheard.show.icon": "Icons",
    "gui.barelyheard.show.distance": "Fade by distance", "gui.barelyheard.show.meters": "Meters",
    "gui.barelyheard.show.height": "Height", "gui.barelyheard.show.name": "Names",
    "gui.barelyheard.show.heads": "Mob heads",
    "gui.barelyheard.show.silenced": "Silenced sounds", "gui.barelyheard.show.own": "Own sounds",
    "gui.barelyheard.show.radius": "Ring size", "gui.barelyheard.show.thickness": "Arc thickness", "gui.barelyheard.show.scale": "Icon size",
    "gui.barelyheard.show.opacity": "Opacity", "gui.barelyheard.show.duration": "Duration (ticks)",
    "gui.barelyheard.show.markers": "Most markers", "gui.barelyheard.show.minvolume": "Min volume",
    "gui.barelyheard.show.maxrange": "Max range",
    "key.barelyheard.open": "Open Barely Heard", "key.barelyheard.mute_last": "Mute last sound",
    "key.barelyheard.visualizer": "Toggle visualizer",
    "key.category.barelyheard.keys": "Barely Heard", "key.categories.barelyheard": "Barely Heard",
}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def save(image, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


shutil.rmtree(ASSETS / "textures/gui", ignore_errors=True)


def smooth(image, name):
    """A white, linear filtered visualizer texture."""
    path = ASSETS / f"textures/gui/{name}.png"
    save(image, path)
    write(path.with_suffix(".png.mcmeta"), {"texture": {"blur": True, "clamp": True}})


def icon(name):
    size = 256
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)

    def oval(x, y, rx, ry=None, fill=255):
        ry = rx if ry is None else ry
        d.ellipse((x - rx, y - ry, x + rx, y + ry), fill=fill)

    def line(points, width, fill=255):
        d.line(points, fill=fill, width=width, joint="curve")
        for x, y in (points[0], points[-1]):
            oval(x, y, width / 2, fill=fill)

    if name == "footsteps":
        for x, y in ((86, 76), (170, 148)):
            oval(x, y, 30, 44)
            oval(x, y + 66, 22, 18)
    elif name == "hostile":
        oval(128, 112, 88, 84)
        d.rounded_rectangle((76, 160, 180, 224), 20, fill=255)
        oval(94, 118, 24, fill=0)
        oval(162, 118, 24, fill=0)
        d.polygon([(128, 140), (114, 170), (142, 170)], fill=0)
    elif name == "friendly":
        oval(86, 96, 52)
        oval(170, 96, 52)
        d.polygon([(40, 122), (216, 122), (128, 222)], fill=255)
    elif name == "players":
        oval(128, 76, 48)
        d.pieslice((40, 134, 216, 306), 180, 360, fill=255)
    elif name == "explosion":
        points = []
        for i in range(20):
            r = 112 if i % 2 == 0 else 52
            a = math.pi * i / 10
            points.append((128 + r * math.sin(a), 128 - r * math.cos(a)))
        d.polygon(points, fill=255)
    elif name == "container":
        d.rounded_rectangle((36, 56, 220, 208), 24, fill=255)
        d.rectangle((36, 108, 220, 124), fill=0)
        d.rounded_rectangle((108, 96, 148, 150), 10, fill=0)
        d.rounded_rectangle((118, 106, 138, 140), 6, fill=255)
    elif name == "blocks":
        d.polygon([(128, 28), (218, 76), (128, 124), (38, 76)], fill=255)
        d.polygon([(34, 92), (118, 138), (118, 230), (34, 182)], fill=255)
        d.polygon([(222, 92), (138, 138), (138, 230), (222, 182)], fill=255)
    elif name == "liquid":
        oval(128, 160, 68)
        d.polygon([(128, 24), (68, 128), (188, 128)], fill=255)
    elif name == "projectile":
        line([(52, 204), (176, 80)], 24)
        d.polygon([(224, 32), (130, 58), (198, 126)], fill=255)
        line([(52, 204), (48, 156)], 20)
        line([(52, 204), (100, 208)], 20)
    elif name == "vehicle":
        d.polygon([(30, 80), (226, 80), (200, 170), (56, 170)], fill=255)
        oval(84, 196, 26)
        oval(172, 196, 26)
    elif name == "weather":
        oval(92, 106, 48)
        oval(142, 86, 60)
        oval(184, 114, 40)
        d.rounded_rectangle((44, 104, 224, 154), 25, fill=255)
        for x in (80, 132, 184):
            line([(x, 180), (x - 20, 220)], 18)
    elif name == "ambient":
        oval(72, 190, 36, 28)
        oval(178, 164, 36, 28)
        line([(100, 186), (100, 68), (206, 42), (206, 160)], 18)
        line([(100, 90), (206, 64)], 22)
    else:
        d.arc((68, 36, 188, 156), 180, 90, fill=255, width=30)
        line([(128, 142), (128, 166)], 30)
        oval(128, 212, 22)
    image = Image.new("RGBA", (64, 64), (255, 255, 255, 0))
    image.putalpha(mask.resize((64, 64), Image.LANCZOS))
    smooth(image, f"icon/{name}")


def fade(edge0, edge1, x):
    t = max(0.0, min(1.0, (x - edge0) / (edge1 - edge0)))
    return t * t * (3 - 2 * t)


def arc(thickness):
    """An arc this many GUI pixels thick, fading along its ends and glowing inward. 8 texels to a GUI pixel."""
    image = Image.new("RGBA", (256, 128), (255, 255, 255, 0))
    radius, top, half = 480.0, 48.0, thickness * 4
    for y in range(128):
        for x in range(256):
            dx, dy = x + 0.5 - 128, y + 0.5 - (top + radius)
            off = math.hypot(dx, dy) - radius
            angle = abs(math.degrees(math.atan2(dx, -dy)))
            core = 1 - fade(half - 3, half + 3, abs(off))
            glow = 0.45 * (1 - fade(0, half + 28, -off)) if off < 0 else 0
            alpha = max(core, glow) * (1 - fade(5, 13.5, angle))
            image.putpixel((x, y), (255, 255, 255, round(alpha * 255)))
    smooth(image, f"arc/{thickness}")


def badge():
    """The disc behind a marker's picture, and its rim."""
    disc = Image.new("RGBA", (128, 128), (255, 255, 255, 0))
    rim = disc.copy()
    for y in range(128):
        for x in range(128):
            r = math.hypot(x + 0.5 - 64, y + 0.5 - 64)
            inside = 1 - fade(59, 62, r)
            disc.putpixel((x, y), (255, 255, 255, round(inside * (150 + 100 * fade(20, 60, r)))))
            rim.putpixel((x, y), (255, 255, 255, round(inside * fade(51, 55, r) * 255)))
    smooth(disc, "disc")
    smooth(rim, "rim")


for name in KINDS:
    icon(name)
    EN[f"gui.barelyheard.kind.{name}"] = name.capitalize()
for thickness in range(1, 11):
    arc(thickness)
badge()

for tier, trim in TRIM.items():
    image = Image.new("RGBA", (16, 16), (38, 36, 48, 255))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                shade = 1.0 if x == 0 or y == 0 else 0.65
                image.putpixel((x, y), tuple(int(c * shade) for c in trim) + (255,))
                continue
            # acoustic foam: wedges in 7x7 tiles, turned every other tile
            tx, ty = (x - 1) // 7, (y - 1) // 7
            along = (x - 1) % 7 if (tx + ty) % 2 == 0 else (y - 1) % 7
            level = [30, 42, 58, 72, 52, 36, 24][along]
            image.putpixel((x, y), (level, level - 2, level + 12, 255))
    # pips for the tier
    for pip in range(tier):
        image.putpixel((3 + pip * 2 + (5 - tier), 14), trim + (255,))
        image.putpixel((3 + pip * 2 + (5 - tier), 13), trim + (255,))
    block = f"muffler_{tier}"
    save(image, ASSETS / f"textures/block/{block}.png")
    write(ASSETS / f"blockstates/{block}.json", {"variants": {"": {"model": f"barelyheard:block/{block}"}}})
    write(ASSETS / f"models/block/{block}.json",
          {"parent": "minecraft:block/cube_all", "textures": {"all": f"barelyheard:block/{block}"}})
    write(ASSETS / f"models/item/{block}.json", {"parent": f"barelyheard:block/{block}"})
    write(ASSETS / f"items/{block}.json",
          {"model": {"type": "minecraft:model", "model": f"barelyheard:block/{block}"}})
    EN[f"block.barelyheard.{block}"] = f"Muffler Block {['I', 'II', 'III', 'IV', 'V'][tier - 1]}"

write(ASSETS / "lang/en_us.json", dict(sorted(EN.items())))

# data: 1.21 and later use singular folders and {"id"} results, 1.20.1 plural folders and {"item"}
SURROUND = {2: "minecraft:iron_ingot", 3: "minecraft:gold_ingot", 4: "minecraft:diamond",
            5: "minecraft:netherite_ingot"}


def recipe(tier, ingredient, result):
    if tier == 1:
        pattern, keys = ["WWW", "WNW", "WWW"], {"W": ingredient(tag="minecraft:wool"),
                                                "N": ingredient(item="minecraft:note_block")}
    else:
        pattern, keys = ["MMM", "MPM", "MMM"], {"M": ingredient(item=SURROUND[tier]),
                                                "P": ingredient(item=f"barelyheard:muffler_{tier - 1}")}
    return {"type": "minecraft:crafting_shaped", "category": "redstone", "pattern": pattern, "key": keys,
            "result": result(f"barelyheard:muffler_{tier}")}


def loot(tier):
    return {"type": "minecraft:block", "pools": [{"rolls": 1,
            "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": f"barelyheard:muffler_{tier}"}]}]}


# 26.x writes an ingredient as a string, 1.21.1 and 1.20.1 as an object
FORMATS = {
    "data-26": ("recipe", "loot_table", lambda item=None, tag=None: item or "#" + tag, lambda i: {"id": i}),
    "data-1.21": ("recipe", "loot_table", lambda **k: k, lambda i: {"id": i}),
    "data-1.20": ("recipes", "loot_tables", lambda **k: k, lambda i: {"item": i}),
}
for folder, (recipes, tables, ingredient, result) in FORMATS.items():
    base = ROOT / "data-packs" / folder / "data/barelyheard"
    for tier in TRIM:
        write(base / recipes / f"muffler_{tier}.json", recipe(tier, ingredient, result))
        write(base / tables / "blocks" / f"muffler_{tier}.json", loot(tier))
