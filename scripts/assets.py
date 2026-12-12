"""Draws the mod's original textures and writes its JSON assets, data and translations."""
import json
import pathlib

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "common/src/main/resources"
ASSETS = RES / "assets/barelyheard"

ICONS = {
    "footsteps": ["..##....", "..##....", "..##....", "......##", ".##...##", ".##...##", ".##.....", "........"],
    "hostile": ["#......#", "##....##", "########", "#..##..#", "#..##..#", "########", ".#.##.#.", "........"],
    "friendly": [".##..##.", "########", "########", "########", ".######.", "..####..", "...##...", "........"],
    "players": ["..####..", "..####..", "..####..", "...##...", ".######.", "########", "########", "########"],
    "explosion": ["#..#...#", ".#.#..#.", "..####..", "########", "..####..", "..####..", ".#..#.#.", "#...#..#"],
    "container": [".######.", "########", "#......#", "########", "###..###", "#..##..#", "#......#", "########"],
    "blocks": ["########", "#..#...#", "########", "#...#..#", "########", "#.#....#", "########", "........"],
    "liquid": ["...##...", "...##...", "..####..", ".######.", "##.#####", "##.#####", ".######.", "..####.."],
    "projectile": [".....###", "......##", ".....#.#", "....#...", "...#....", "#.#.....", ".##.....", ".###...."],
    "vehicle": ["........", "........", "#......#", "#......#", "########", "########", ".##..##.", ".##..##."],
    "weather": ["..###...", ".#####..", "########", "########", "........", ".#..#..#", "#..#..#.", "........"],
    "ambient": ["...####.", "...#..#.", "...#..#.", "...#..#.", ".###.###", "####.###", ".##...#.", "........"],
    "other": ["..####..", ".##..##.", ".....##.", "....##..", "...##...", "...##...", "........", "...##..."],
}
TRIM = {1: (232, 232, 232), 2: (216, 216, 216), 3: (250, 206, 66), 4: (86, 222, 214), 5: (138, 92, 150)}
TRIM[1] = (176, 122, 72)
EN = {
    "gui.barelyheard.title": "Barely Heard", "gui.barelyheard.visualizer": "Visualizer",
    "gui.barelyheard.volume": "Volume", "gui.barelyheard.reset": "Reset", "gui.barelyheard.scope": "Scope",
    "gui.barelyheard.range": "Show range", "gui.barelyheard.radius": "Radius: %s", "gui.barelyheard.place": "Position",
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
    "gui.barelyheard.show.silenced": "Silenced sounds", "gui.barelyheard.show.own": "Own sounds",
    "gui.barelyheard.show.radius": "Ring size", "gui.barelyheard.show.scale": "Icon size",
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


for name, rows in ICONS.items():
    image = Image.new("RGBA", (8, 8))
    for y, row in enumerate(rows):
        for x, pixel in enumerate(row):
            if pixel == "#":
                image.putpixel((x, y), (255, 255, 255, 255))
    save(image, ASSETS / f"textures/gui/glyph/{name}.png")
    EN[f"gui.barelyheard.kind.{name}"] = name.capitalize()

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
