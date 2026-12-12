"""Builds the "Sound Showcase" world: a walk through every biome group, then a station for every block sound.

    python scripts/showcase.py <minecraft_server.jar> <work folder> <java.exe>

Runs a plain dedicated server on 127.0.0.1 (game 8848, RCON 8859), builds the map with commands and stops it. The work
folder needs an eula.txt that was already accepted. The finished world is <work folder>/world.
"""
import io
import json
import pathlib
import random
import shutil
import socket
import struct
import subprocess
import sys
import time
import zipfile

jar, work, java = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), sys.argv[3]
world = work / "world"
pack = world / "datapacks/showcase"

PLOT = 48
COLUMNS = 6
G = 63  # the ground block; you stand at G + 1
NS = "bhshow"


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1))


def datapack():
    outer = zipfile.ZipFile(jar)
    inner = next(n for n in outer.namelist() if n.startswith("META-INF/versions/") and n.endswith(".jar"))
    data = zipfile.ZipFile(io.BytesIO(outer.read(inner)))

    def vanilla(name):
        return json.loads(data.read(f"data/minecraft/{name}.json"))

    version = json.loads(data.read("version.json"))["pack_version"]
    form = [version["data_major"], version["data_minor"]]
    write(pack / "pack.mcmeta", {"pack": {"description": "Sound showcase", "min_format": form, "max_format": form}})
    base = pack / "data" / NS / "worldgen"

    quiet = vanilla("worldgen/biome/the_void")
    quiet.update(features=[], has_precipitation=True, temperature=0.8)
    write(base / "biome/quiet.json", quiet)

    flat = vanilla("worldgen/noise_settings/overworld")
    flat["noise_router"]["final_density"] = {"type": "minecraft:gradient", "axis": "y", "from_coordinate": G - 3,
                                             "from_value": 1, "to_coordinate": G + 5, "to_value": -1}
    flat.update(sea_level=100, default_fluid="minecraft:air")
    flat.pop("aquifers", None)
    write(base / "noise_settings/flat.json", flat)

    preset = vanilla("worldgen/world_preset/normal")
    preset["dimensions"]["minecraft:overworld"]["generator"] = {
        "type": "minecraft:noise", "biome_source": {"type": "minecraft:fixed", "biome": f"{NS}:quiet"},
        "settings": f"{NS}:flat"}
    write(base / "world_preset/showcase.json", preset)


class Rcon:
    def __init__(self):
        self.socket = socket.create_connection(("127.0.0.1", 8859), timeout=60)
        self.send(3, "showcase")

    def read(self, size):
        data = b""
        while len(data) < size:
            data += self.socket.recv(size - len(data))
        return data

    def send(self, kind, text):
        body = struct.pack("<ii", 1, kind) + text.encode() + b"\0\0"
        self.socket.sendall(struct.pack("<i", len(body)) + body)
        size = struct.unpack("<i", self.read(4))[0]
        return self.read(size)[8:-2].decode(errors="replace")


BAD = ("Unknown", "Incorrect", "Expected", "Invalid", "not loaded", "Can't", "Could not", "Failed", "No ")
failures = []
rcon = None


def run(command):
    for _ in range(60):
        answer = rcon.send(2, command)
        if "not loaded" not in answer:
            break
        time.sleep(0.5)
    if any(word in answer for word in BAD) and "No blocks were filled" not in answer:
        failures.append(f"{command} -> {answer}")


def fill(x1, y1, z1, x2, y2, z2, block, extra=""):
    run(f"fill {x1} {y1} {z1} {x2} {y2} {z2} {block}{extra}")


def put(x, y, z, block):
    run(f"setblock {x} {y} {z} {block}")


def sign(x, z, name, rotation=4):
    words = name.replace("_", " ").capitalize()
    put(x, G + 1, z, f'oak_sign[rotation={rotation}]{{front_text:{{messages:["","{words}","",""]}},'
                     f'back_text:{{messages:["","{words}","",""]}}}}')


# name: biome, ground, trees, how many, small things, how many
PLOTS = [
    ("plains", "plains", "grass_block", [], 0, ["short_grass", "dandelion", "poppy"], 220),
    ("forest", "forest", "grass_block", ["oak", "birch"], 26, ["short_grass", "poppy"], 90),
    ("dark_forest", "dark_forest", "grass_block", ["dark_oak", "huge_red_mushroom"], 18, ["short_grass"], 60),
    ("pale_garden", "pale_garden", "pale_moss_block", ["pale_oak"], 18, ["pale_moss_carpet"], 90),
    ("jungle", "jungle", "grass_block", ["jungle_tree", "mega_jungle_tree"], 24, ["fern", "short_grass"], 200),
    ("swamp", "swamp", "grass_block", ["oak", "mangrove"], 10, ["short_grass", "brown_mushroom"], 60),
    ("taiga", "taiga", "podzol", ["spruce", "pine"], 26, ["fern"], 80),
    ("snowy", "snowy_plains", "snow_block", ["spruce"], 5, ["snow"], 260),
    ("mountains", "jagged_peaks", "stone", [], 0, [], 0),
    ("desert", "desert", "sand", [], 0, ["dead_bush"], 40),
    ("savanna", "savanna", "coarse_dirt", ["acacia"], 12, ["short_grass", "tall_grass"], 120),
    ("beach", "beach", "sand", [], 0, [], 0),
    ("ocean", "ocean", "gravel", [], 0, [], 0),
    ("river", "river", "grass_block", ["oak"], 6, ["short_grass"], 80),
    ("cherry", "cherry_grove", "grass_block", ["cherry"], 18, ["pink_petals"], 200),
    ("mushroom", "mushroom_fields", "mycelium", ["huge_red_mushroom", "huge_brown_mushroom"], 12,
     ["red_mushroom", "brown_mushroom"], 60),
    ("caves", None, "stone", [], 0, ["cobblestone"], 30),
    ("lush_caves", "lush_caves", "moss_block", [], 0, ["azalea", "moss_carpet", "flowering_azalea"], 80),
    ("dripstone_caves", "dripstone_caves", "dripstone_block", [], 0, ["pointed_dripstone"], 70),
    ("deep_dark", "deep_dark", "deepslate", [], 0, ["sculk_vein[down=true]"], 90),
    ("nether_wastes", "nether_wastes", "netherrack", [], 0, ["glowstone", "nether_brick_fence"], 30),
    ("soul_sand_valley", "soul_sand_valley", "soul_soil", [], 0, ["bone_block"], 40),
    ("crimson_forest", "crimson_forest", "crimson_nylium", ["crimson_fungus"], 24, ["crimson_roots"], 120),
    ("warped_forest", "warped_forest", "warped_nylium", ["warped_fungus"], 24, ["warped_roots"], 120),
    ("basalt_deltas", "basalt_deltas", "blackstone", [], 0, ["basalt", "polished_basalt", "magma_block"], 90),
    ("end", "the_end", "end_stone", [], 0, ["obsidian", "purpur_pillar"], 25),
]
ROOFED = {"caves", "lush_caves", "dripstone_caves", "deep_dark"}
ROWS = (len(PLOTS) + COLUMNS - 1) // COLUMNS


def cell(index):
    """The corner and the walking direction of the nth plot: the rows snake back and forth."""
    row, step = divmod(index, COLUMNS)
    column = step if row % 2 == 0 else COLUMNS - 1 - step
    return column * PLOT, row * PLOT, 1 if row % 2 == 0 else -1


def plot(index, name, biome, ground, trees, tree_count, small, small_count):
    x, z, way = cell(index)
    far_x, far_z, middle = x + PLOT - 1, z + PLOT - 1, PLOT // 2
    rand = random.Random(name)
    if biome:
        for half in (0, 24):
            run(f"fillbiome {x} 56 {z + half} {far_x} 75 {z + half + 23} minecraft:{biome}")
    fill(x, G, z, far_x, G, far_z, ground)
    if name in ("beach", "ocean"):
        # open water to the north of the path
        fill(x + 1, G - 2, z + 1, far_x - 1, G, z + (middle - 6 if name == "beach" else middle - 4), "water")
    if name == "ocean":
        fill(x + 1, G - 2, z + middle + 4, far_x - 1, G, far_z - 1, "water")
    if name == "river":
        for start in range(x, x + PLOT, 4):
            bend = rand.randint(-2, 2)
            fill(start, G - 1, z + 8 + bend, start + 3, G, z + 14 + bend, "water")
    if name == "swamp":
        for _ in range(12):
            px, pz = rand.randint(x + 2, far_x - 6), rand.choice([rand.randint(z + 2, z + 16),
                                                                  rand.randint(z + 30, far_z - 6)])
            fill(px, G, pz, px + rand.randint(2, 4), G, pz + rand.randint(2, 4), "water")
    if name == "mountains":
        for _ in range(14):
            px, pz = rand.randint(x + 6, far_x - 6), rand.choice([z + rand.randint(6, 14), z + rand.randint(34, 42)])
            height = rand.randint(5, 14)
            for level in range(height):
                size = max(0, (height - level) // 3)
                fill(px - size, G + 1 + level, pz - size, px + size, G + 1 + level, pz + size,
                     "snow_block" if level > height - 3 else "stone")

    def spot():
        return rand.randint(x + 3, far_x - 3), z + rand.choice([rand.randint(3, middle - 5),
                                                               rand.randint(middle + 5, PLOT - 4)])

    grown = 0
    for _ in range(tree_count):
        px, pz = spot()
        # a tree that does not fit where it lands is simply left out
        grown += "Placed" in rcon.send(2, f"place feature minecraft:{rand.choice(trees)} {px} {G + 1} {pz}")
    if tree_count:
        print(f"  {name}: {grown} of {tree_count} trees")
    for _ in range(small_count):
        px, pz = spot()
        rcon.send(2, f"setblock {px} {G + 1} {pz} {rand.choice(small)} keep")
    if name == "desert":
        for _ in range(24):
            px, pz = spot()
            fill(px, G + 1, pz, px, G + rand.randint(1, 3), pz, "cactus")
    if name in ROOFED:
        x1, z1, x2, z2, top = x + 3, z + 3, far_x - 3, far_z - 3, G + 7
        for wall in ((x1, z1, x2, z1), (x1, z2, x2, z2), (x1, z1, x1, z2), (x2, z1, x2, z2)):
            fill(wall[0], G + 1, wall[1], wall[2], top, wall[3], "stone")
        fill(x1, top, z1, x2, top, z2, "stone")
        for px in range(x1 + 4, x2 - 2, 7):
            for pz in range(z1 + 4, z2 - 2, 7):
                put(px, top, pz, "glowstone")
        if name == "dripstone_caves":
            for _ in range(60):
                px, pz = rand.randint(x1 + 1, x2 - 1), rand.randint(z1 + 1, z2 - 1)
                rcon.send(2, f"setblock {px} {top - 1} {pz} pointed_dripstone[vertical_direction=down] keep")
        # a doorway on every side the path can come from
        for door in ((x1, z + middle - 1, x1, z + middle + 1), (x2, z + middle - 1, x2, z + middle + 1),
                     (x + middle - 1, z1, x + middle + 1, z1), (x + middle - 1, z2, x + middle + 1, z2)):
            fill(door[0], G + 1, door[1], door[2], G + 4, door[3], "air")


def path():
    for index in range(len(PLOTS)):
        x, z, way = cell(index)
        cz, cx = z + PLOT // 2, x + PLOT // 2
        turns_here = index % COLUMNS == COLUMNS - 1 and index + 1 < len(PLOTS)
        entered_from_above = index % COLUMNS == 0 and index > 0
        legs = [(x, cz - 1, x + PLOT - 1, cz + 1)]
        if turns_here:
            legs.append((cx - 1, cz, cx + 1, z + PLOT - 1))
        if entered_from_above:
            legs.append((cx - 1, z, cx + 1, cz))
        for x1, z1, x2, z2 in legs:
            fill(x1, G + 1, z1, x2, G + 4, z2, "air")
            fill(x1, G, z1, x2, G, z2, "smooth_stone")
        name = PLOTS[index][0]
        sign(x + 6 if way > 0 else x + PLOT - 7, cz - 2, name, 4 if way > 0 else 12)


STATION = 18
BLOCK_Z = ROWS * PLOT + 24


def station(index, name):
    row, column = divmod(index, 6)
    x, z = 8 + column * STATION, BLOCK_Z + row * STATION
    y = G + 1
    sign(x, z - 3, name, 8)
    one = {"torch": "torch", "soul_torch": "soul_torch", "lantern": "lantern", "candle": "candle[lit=true,candles=4]",
           "campfire": "campfire", "soul_campfire": "soul_campfire", "furnace": "furnace[lit=true]",
           "blast_furnace": "blast_furnace[lit=true]", "smoker": "smoker[lit=true]",
           "brewing_stand": "brewing_stand[has_bottle_0=true,has_bottle_1=true]", "enchanting_table": "enchanting_table",
           "beacon": "beacon", "grindstone": "grindstone", "barrel": "barrel", "bee_nest": "bee_nest",
           "cauldron_drip": "water_cauldron[level=3]", "end_rod": "end_rod"}
    if name in one:
        put(x, y, z, one[name])
    elif name in ("magma", "sculk", "ice_creak"):
        fill(x - 1, G, z - 1, x + 1, G, z + 1, {"magma": "magma_block", "sculk": "sculk", "ice_creak": "packed_ice"}[name])
    elif name in ("lava", "water_lap"):
        fill(x - 1, G, z - 1, x + 1, G, z + 1, "lava" if name == "lava" else "water")
    elif name == "door_rattle":
        put(x, y, z, "oak_door[half=lower]")
        put(x, y + 1, z, "oak_door[half=upper]")
    elif name == "trapdoor_rattle":
        put(x, y, z, "oak_trapdoor")
    elif name == "gate_rattle":
        fill(x - 1, y, z, x + 1, y, z, "oak_fence_gate")
    elif name == "pane_rattle":
        fill(x - 1, y, z, x + 1, y + 1, z, "glass_pane[east=true,west=true]")
    elif name in ("chain", "sign_squeak"):
        fill(x - 1, y, z, x - 1, y + 3, z, "oak_fence")
        fill(x - 1, y + 3, z, x, y + 3, z, "oak_planks")
        if name == "chain":
            fill(x, y + 1, z, x, y + 2, z, "iron_chain")
        else:
            put(x, y + 2, z, "oak_hanging_sign[attached=false]")
    elif name.startswith("rain_"):
        roof = {"rain_wood": "oak_planks", "rain_stone": "stone_bricks", "rain_glass": "glass",
                "rain_copper": "copper_block"}[name]
        for px in (x - 2, x + 2):
            for pz in (z - 2, z + 2):
                fill(px, y, pz, px, y + 2, pz, "oak_fence")
        fill(x - 2, y + 3, z - 2, x + 2, y + 3, z + 2, roof)
    elif name == "banner":
        fill(x - 1, y, z, x + 1, y, z, "white_banner")
    elif name == "leaves":
        fill(x - 1, y, z - 1, x + 1, y + 2, z + 1, "oak_leaves[persistent=true]")
    elif name == "portal":
        fill(x - 2, G, z, x + 1, G + 4, z, "obsidian")
        fill(x - 1, G + 1, z, x, G + 3, z, "nether_portal[axis=x]")
    elif name == "amethyst":
        put(x, y, z, "amethyst_block")
        put(x, y + 1, z, "amethyst_cluster")
    else:
        failures.append(f"no station for {name}")


BLOCKS = ("torch soul_torch lantern candle campfire soul_campfire furnace blast_furnace smoker magma lava door_rattle "
          "trapdoor_rattle gate_rattle pane_rattle chain sign_squeak rain_wood rain_stone rain_glass rain_copper banner "
          "leaves brewing_stand enchanting_table beacon portal grindstone barrel bee_nest cauldron_drip water_lap sculk "
          "amethyst end_rod ice_creak").split()


def controls():
    """Buttons beside the start, each on a command block: time and weather."""
    cz = PLOT // 2
    for i, (name, command) in enumerate([("day", "time set noon"), ("night", "time set midnight"),
                                         ("clear", "weather clear"), ("rain", "weather rain"),
                                         ("thunder", "weather thunder")]):
        x = 2 + i * 2
        put(x, G + 1, cz + 4, f'command_block{{Command:"{command}"}}')
        put(x, G + 2, cz + 4, "stone_button[face=floor]")
        sign(x, cz + 3, name, 8)


def load(x1, z1, x2, z2, how="add"):
    run(f"forceload {how} {x1} {z1} {x2} {z2}")


def build():
    for rule, value in [("advance_time", "false"), ("advance_weather", "false"), ("spawn_mobs", "false"),
                        ("fire_spread_radius_around_player", "0"), ("respawn_radius", "0"),
                        ("command_block_output", "false"), ("send_command_feedback", "true")]:
        run(f"gamerule {rule} {value}")
    run("difficulty peaceful")
    run("time set noon")
    run("weather clear")
    for index, spec in enumerate(PLOTS):
        x, z, _ = cell(index)
        load(x, z, x + PLOT - 1, z + PLOT - 1)
        plot(index, *spec)
        print(spec[0], flush=True)
    path()
    load(0, BLOCK_Z - 16, 6 * STATION + 8, BLOCK_Z + 6 * STATION)
    fill(0, G, BLOCK_Z - 8, 6 * STATION + 8, G, BLOCK_Z + 6 * STATION - 8, "grass_block")
    # from the end of the biome walk to the block stations
    last_x, last_z, _ = cell(len(PLOTS) - 1)
    cx = last_x + PLOT // 2
    load(cx - 1, last_z + PLOT, cx + 1, BLOCK_Z - 17)
    fill(cx - 1, G, last_z + PLOT // 2, cx + 1, G, BLOCK_Z - 8, "smooth_stone")
    fill(cx - 1, G + 1, last_z + PLOT // 2, cx + 1, G + 4, BLOCK_Z - 8, "air")
    for index, name in enumerate(BLOCKS):
        station(index, name)
    controls()
    sign(3, PLOT // 2 - 3, "start", 4)
    run(f"setworldspawn 2 {G + 1} {PLOT // 2} -90 0")
    run("forceload remove all")
    run("save-all flush")


def main():
    global rcon
    shutil.rmtree(world, ignore_errors=True)
    datapack()
    (work / "server.properties").write_text("\n".join([
        "level-name=world", f"level-type={NS}\\:showcase", "generate-structures=false", "gamemode=creative",
        "difficulty=peaceful", "spawn-protection=0", "enable-command-block=true", "server-ip=127.0.0.1",
        "server-port=8848", "enable-rcon=true", "rcon.port=8859", "rcon.password=showcase", "online-mode=false",
        "view-distance=6", "max-players=1", "allow-nether=true"]) + "\n")
    with open(work / "server-output.log", "w") as log:
        server = subprocess.Popen([java, "-Xmx3G", "-jar", str(jar), "--nogui"], cwd=work, stdout=log,
                                  stderr=subprocess.STDOUT)
        try:
            for _ in range(180):
                if server.poll() is not None:
                    sys.exit("the server stopped early, see server-output.log")
                try:
                    rcon = Rcon()
                    break
                except OSError:
                    time.sleep(1)
            build()
            rcon.send(2, "stop")
            server.wait(timeout=180)
        finally:
            if server.poll() is None:
                server.kill()
    print(f"{len(failures)} failed commands")
    for failure in failures[:25]:
        print(failure)


main()
