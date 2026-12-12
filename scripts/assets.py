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
    "gui.barelyheard.changed": "Changed", "gui.barelyheard.tip.changed": "List only volumes that are not 100%",
    "gui.barelyheard.tip.effects": "Echo and muffling that follow where you are",
    "gui.barelyheard.tip.enabled": "Show sounds around the crosshair",
    "gui.barelyheard.tip.icon": "A picture for each sound",
    "gui.barelyheard.tip.distance": "Far sounds are fainter",
    "gui.barelyheard.tip.meters": "How many blocks away",
    "gui.barelyheard.tip.height": "Whether it is above or below you",
    "gui.barelyheard.tip.heads": "The head of the creature that made it",
    "gui.barelyheard.tip.name": "The name of the sound",
    "gui.barelyheard.tip.silenced": "Also show muted and muffled sounds",
    "gui.barelyheard.tip.own": "Also show sounds you make",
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
    elif name == "break":
        d.polygon([(32, 40), (118, 40), (100, 92), (134, 120), (96, 164), (112, 220), (32, 220)], fill=255)
        d.polygon([(146, 36), (224, 52), (224, 216), (138, 220), (124, 170), (162, 122), (128, 90)], fill=255)
    elif name == "place":
        d.rounded_rectangle((48, 96, 176, 224), 18, fill=255)
        line([(194, 28), (194, 100)], 26)
        line([(158, 64), (230, 64)], 26)
    elif name == "hit":
        line([(64, 208), (162, 110)], 28)
        d.arc((44, 40, 216, 212), 232, 38, fill=255, width=30)
    elif name == "fall":
        line([(128, 32), (128, 140)], 30)
        d.polygon([(70, 116), (186, 116), (128, 182)], fill=255)
        line([(48, 218), (208, 218)], 26)
    elif name == "hurt":
        oval(86, 96, 52)
        oval(170, 96, 52)
        d.polygon([(40, 122), (216, 122), (128, 222)], fill=255)
        d.line([(140, 40), (108, 104), (148, 130), (116, 224)], fill=0, width=22, joint="curve")
    elif name == "death":
        d.rounded_rectangle((60, 36, 196, 216), 66, fill=255)
        d.rectangle((60, 130, 196, 216), fill=255)
        d.rectangle((36, 208, 220, 232), fill=255)
        d.rectangle((116, 70, 140, 160), fill=0)
        d.rectangle((88, 94, 168, 118), fill=0)
    elif name == "attack":
        d.polygon([(220, 36), (210, 92), (110, 192), (64, 146), (164, 46)], fill=255)
        line([(52, 134), (122, 204)], 24)
        line([(80, 176), (44, 212)], 30)
    elif name == "jump":
        line([(128, 224), (128, 100)], 30)
        d.polygon([(70, 116), (186, 116), (128, 36)], fill=255)
        line([(64, 222), (92, 190)], 18)
        line([(192, 222), (164, 190)], 18)
    elif name == "splash":
        for x, y, r in ((128, 64, 26), (66, 100, 20), (190, 100, 20)):
            oval(x, y, r)
        for y in (158, 204):
            line([(36, y), (68, y - 20), (100, y), (132, y - 20), (164, y), (196, y - 20), (222, y - 4)], 22)
    elif name == "eat":
        oval(124, 134, 88)
        for x, y, r in ((208, 80, 36), (176, 46, 30), (220, 128, 24)):
            oval(x, y, r, fill=0)
    elif name in ("open", "close"):
        d.rounded_rectangle((44, 120, 212, 216), 16, fill=255)
        if name == "open":
            d.polygon([(44, 96), (196, 30), (214, 70), (62, 136)], fill=255)
            line([(44, 120), (212, 120)], 14, fill=0)
        else:
            d.rounded_rectangle((44, 72, 212, 128), 20, fill=255)
            line([(44, 124), (212, 124)], 14, fill=0)
            d.rounded_rectangle((110, 110, 146, 158), 8, fill=255)
    elif name == "click":
        d.polygon([(88, 56), (88, 206), (124, 172), (148, 226), (184, 210), (160, 158), (208, 154)], fill=255)
        line([(84, 20), (84, 30)], 18)
        line([(34, 60), (50, 66)], 18)
        line([(132, 30), (122, 40)], 18)
    elif name == "equip":
        d.polygon([(40, 52), (100, 36), (128, 68), (156, 36), (216, 52), (228, 112), (188, 124), (188, 220),
                   (68, 220), (68, 124), (28, 112)], fill=255)
    elif name == "anvil":
        d.polygon([(24, 68), (220, 68), (220, 116), (166, 128), (160, 176), (196, 190), (196, 222), (60, 222),
                   (60, 190), (100, 176), (94, 128), (60, 120)], fill=255)
    elif name == "bell":
        d.pieslice((60, 36, 196, 188), 180, 360, fill=255)
        d.rectangle((60, 110, 196, 174), fill=255)
        d.rounded_rectangle((36, 164, 220, 196), 14, fill=255)
        oval(128, 214, 24)
        oval(128, 34, 16)
    elif name == "xp":
        oval(128, 128, 100)
        oval(128, 128, 74, fill=0)
        d.polygon([(128, 66), (176, 128), (128, 190), (80, 128)], fill=255)
    elif name == "pickup":
        line([(128, 144), (128, 52)], 28)
        d.polygon([(76, 90), (180, 90), (128, 24)], fill=255)
        line([(44, 154), (44, 214), (212, 214), (212, 154)], 28)
    elif name == "fire":
        d.polygon([(128, 20), (178, 92), (192, 62), (214, 150), (190, 208), (128, 232), (66, 208), (44, 150),
                   (64, 90), (92, 120)], fill=255)
        d.polygon([(128, 128), (162, 180), (150, 212), (128, 220), (106, 212), (94, 180)], fill=0)
    elif name == "lava":
        for y in (164, 212):
            line([(36, y), (68, y - 22), (100, y), (132, y - 22), (164, y), (196, y - 22), (222, y - 4)], 26)
        oval(92, 88, 34)
        oval(172, 60, 22)
        oval(164, 112, 14)
    elif name == "portal":
        d.ellipse((52, 24, 204, 232), fill=255)
        d.ellipse((78, 54, 178, 202), fill=0)
        d.arc((100, 82, 156, 174), 90, 360, fill=255, width=18)
    elif name == "thunder":
        d.polygon([(148, 20), (52, 142), (116, 142), (92, 236), (206, 100), (136, 100), (180, 20)], fill=255)
    elif name == "cave":
        d.polygon([(20, 222), (52, 96), (108, 40), (170, 52), (216, 116), (236, 222)], fill=255)
        d.pieslice((74, 120, 182, 260), 180, 360, fill=0)
        d.rectangle((74, 190, 182, 222), fill=0)
    elif name == "firework":
        for i in range(8):
            a = math.pi * i / 4
            line([(128 + 46 * math.cos(a), 128 + 46 * math.sin(a)), (128 + 96 * math.cos(a), 128 + 96 * math.sin(a))], 22)
        oval(128, 128, 22)
    elif name == "bobber":
        line([(128, 16), (128, 92)], 14)
        d.pieslice((68, 80, 188, 200), 180, 360, fill=255)
        d.arc((68, 80, 188, 200), 0, 180, fill=255, width=20)
        line([(128, 196), (128, 232)], 18)
    elif name == "boat":
        d.polygon([(28, 150), (228, 150), (192, 214), (64, 214)], fill=255)
        line([(120, 40), (120, 150)], 18)
        d.polygon([(132, 40), (206, 130), (132, 130)], fill=255)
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


for name in ["break", "place", "hit", "fall", "hurt", "death", "attack", "jump", "splash", "eat", "open", "close",
             "click", "equip", "anvil", "bell", "xp", "pickup", "fire", "lava", "portal", "thunder", "cave", "firework",
             "bobber", "boat"]:
    icon(name)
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

EN["gui.barelyheard.ambience"] = "Ambient sounds"
EN["gui.barelyheard.biomes"] = "Biomes"
EN["gui.barelyheard.block_sounds"] = "Blocks"
for key in ("plains forest dark_forest pale_garden jungle swamp taiga snowy mountains desert savanna beach ocean river "
            "cherry mushroom caves lush_caves dripstone_caves deep_dark nether_wastes soul_sand_valley crimson_forest "
            "warped_forest basalt_deltas end " + "undergarden crystal_caves lush_end sky_islands corrupted enchanted volcanic wasteland").split():
    EN[f"gui.barelyheard.ambient.{key}"] = key.replace("_", " ").capitalize()
for key in ("torch soul_torch lantern candle campfire soul_campfire furnace blast_furnace smoker magma lava "
            "door_rattle trapdoor_rattle gate_rattle pane_rattle chain sign_squeak rain_wood rain_stone rain_glass "
            "rain_copper banner leaves brewing_stand enchanting_table beacon portal grindstone barrel bee_nest "
            "cauldron_drip water_lap sculk amethyst end_rod ice_creak").split():
    EN[f"gui.barelyheard.block_sound.{key}"] = key.replace("_", " ").capitalize()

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
