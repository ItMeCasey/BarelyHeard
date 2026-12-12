package com.itmecasey.barelyheard.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Which ambient sounds belong to which biome and block. Plain names, so every Minecraft version shares it. */
public final class Ambience {
    public enum Time { ANY, DAY, NIGHT }

    /** Weather a block sound waits for. */
    public enum Weather { ANY, RAIN, THUNDER }

    /** A block's sound: a loop, or a one-off heard about once every so many seconds. */
    public record Emitter(String sound, boolean loop, int seconds, Weather weather) {
    }

    private record Call(String sound, Time time) {
    }

    /** Every biome group, in the order the settings list them. */
    public static final List<String> PLACES = List.of("plains", "forest", "dark_forest", "pale_garden", "jungle",
            "swamp", "taiga", "snowy", "mountains", "desert", "savanna", "beach", "ocean", "river", "cherry",
            "mushroom", "caves", "lush_caves", "dripstone_caves", "deep_dark", "nether_wastes", "soul_sand_valley",
            "crimson_forest", "warped_forest", "basalt_deltas", "end", "undergarden", "crystal_caves", "lush_end",
            "sky_islands", "corrupted", "enchanted", "volcanic", "wasteland");

    /** Every block sound, in the order the settings list them. */
    public static final List<String> BLOCKS = List.of("torch", "soul_torch", "lantern", "candle", "campfire",
            "soul_campfire", "furnace", "blast_furnace", "smoker", "magma", "lava", "door_rattle", "trapdoor_rattle",
            "gate_rattle", "pane_rattle", "chain", "sign_squeak", "rain_wood", "rain_stone", "rain_glass",
            "rain_copper", "banner", "leaves", "brewing_stand", "enchanting_table", "beacon", "portal", "grindstone",
            "barrel", "bee_nest", "cauldron_drip", "water_lap", "sculk", "amethyst", "end_rod", "ice_creak");

    private static final List<String> DAY_AND_NIGHT = List.of("plains", "forest", "dark_forest", "jungle", "swamp",
            "taiga", "snowy", "mountains", "desert", "savanna", "river", "cherry");

    private static final Map<String, List<Call>> CALLS = Map.ofEntries(
            Map.entry("plains", calls("lark", Time.DAY, "bees", Time.DAY)),
            Map.entry("forest", calls("woodpecker", Time.DAY, "owl", Time.NIGHT, "trunk_creak", Time.ANY)),
            Map.entry("dark_forest", calls("crow", Time.DAY, "twig_snap", Time.ANY)),
            Map.entry("pale_garden", calls("whispers", Time.ANY)),
            Map.entry("jungle", calls("parrot", Time.DAY, "monkey", Time.DAY)),
            Map.entry("swamp", calls("frog", Time.ANY, "loon", Time.NIGHT)),
            Map.entry("taiga", calls("raven", Time.DAY, "wolf_howl", Time.NIGHT, "snow_drop", Time.ANY)),
            Map.entry("snowy", calls("ice_groan", Time.ANY)),
            Map.entry("mountains", calls("eagle", Time.DAY, "rockfall", Time.ANY)),
            Map.entry("desert", calls("coyote", Time.NIGHT, "rattlesnake", Time.ANY)),
            Map.entry("savanna", calls("hyena", Time.ANY)),
            Map.entry("beach", calls("gull", Time.DAY)),
            Map.entry("ocean", calls("buoy_bell", Time.ANY)),
            Map.entry("river", calls("fish_splash", Time.ANY)),
            Map.entry("cherry", calls("wind_chime", Time.ANY)),
            Map.entry("mushroom", calls("drip", Time.ANY)),
            Map.entry("caves", calls("rocks_shift", Time.ANY, "bats", Time.ANY)),
            Map.entry("deep_dark", calls("heartbeat", Time.ANY)),
            Map.entry("undergarden", calls("undergarden_groan", Time.ANY)),
            Map.entry("crystal_caves", calls("crystal_chime", Time.ANY)),
            Map.entry("lush_end", calls("end_chirp", Time.ANY)),
            Map.entry("sky_islands", calls("sky_gust", Time.ANY)),
            Map.entry("corrupted", calls("skitter", Time.ANY)),
            Map.entry("enchanted", calls("bell_shimmer", Time.ANY)),
            Map.entry("volcanic", calls("lava_burst", Time.ANY)),
            Map.entry("wasteland", calls("rubble_gust", Time.ANY)));

    private Ambience() {
    }

    private static List<Call> calls(Object... pairs) {
        List<Call> calls = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            calls.add(new Call((String) pairs[i], (Time) pairs[i + 1]));
        }
        return List.copyOf(calls);
    }

    private static boolean has(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** Modded biomes by id, from assets/barelyheard/biomes.txt. */
    private static final Map<String, String> MODDED = modded();

    /** The groups that are heard as themselves however deep you are. */
    private static final List<String> OWN = List.of("caves", "deep_dark", "lush_caves", "dripstone_caves",
            "nether_wastes", "soul_sand_valley", "crimson_forest", "warped_forest", "basalt_deltas", "end",
            "undergarden", "crystal_caves", "lush_end");

    private static Map<String, String> modded() {
        Map<String, String> map = new HashMap<>();
        try (var in = Ambience.class.getResourceAsStream("/assets/barelyheard/biomes.txt")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String[] parts = line.trim().split(" ");
                if (parts.length == 2) {
                    map.put(parts[0], parts[1]);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Map.copyOf(map);
    }

    /** The modded biomes that are listed by id. */
    public static Map<String, String> moddedBiomes() {
        return MODDED;
    }

    /**
     * The group for a biome, or null for one that matches nothing. Listed biomes go by their id and the rest by the
     * words in their names. Underground with no sky over you, any biome that is not its own kind of place sounds like
     * caves. The Nether and the End never borrow the sounds of the overworld.
     */
    public static String place(String biome, boolean underground, String dimension) {
        String name = biome.substring(biome.indexOf(':') + 1);
        String listed = MODDED.get(biome);
        if (listed == null && OWN.contains(name)) {
            listed = name;
        }
        if (listed == null && (name.equals("the_end") || name.startsWith("end_") || name.equals("small_end_islands"))) {
            listed = "end";
        }
        boolean elsewhere = dimension.equals("minecraft:the_nether") || dimension.equals("minecraft:the_end");
        if (listed != null && (elsewhere || OWN.contains(listed))) {
            return listed;
        }
        if (dimension.equals("minecraft:the_nether")) {
            if (has(name, "crimson", "wart")) {
                return "crimson_forest";
            }
            if (has(name, "warped")) {
                return "warped_forest";
            }
            if (has(name, "soul", "bone")) {
                return "soul_sand_valley";
            }
            return has(name, "basalt", "delta", "volcan") ? "basalt_deltas" : "nether_wastes";
        }
        if (dimension.equals("minecraft:the_end")) {
            return "end";
        }
        if (underground) {
            return "caves";
        }
        if (listed != null) {
            return listed;
        }
        if (has(name, "mushroom")) {
            return "mushroom";
        }
        if (has(name, "cherry")) {
            return "cherry";
        }
        if (has(name, "pale")) {
            return "pale_garden";
        }
        if (has(name, "dark_forest")) {
            return "dark_forest";
        }
        if (has(name, "beach", "shore")) {
            return "beach";
        }
        if (has(name, "ocean")) {
            return "ocean";
        }
        if (has(name, "river")) {
            return "river";
        }
        if (has(name, "jungle", "bamboo", "rainforest")) {
            return "jungle";
        }
        if (has(name, "swamp", "marsh", "bog")) {
            return "swamp";
        }
        if (has(name, "taiga", "grove")) {
            return "taiga";
        }
        if (has(name, "savanna")) {
            return "savanna";
        }
        if (has(name, "desert", "badlands")) {
            return "desert";
        }
        if (has(name, "peak", "slopes", "windswept", "mountain", "highland")) {
            return "mountains";
        }
        if (has(name, "snow", "ice", "frozen", "tundra")) {
            return "snowy";
        }
        if (has(name, "forest", "wood")) {
            return "forest";
        }
        return has(name, "plains", "meadow", "field", "prairie") ? "plains" : null;
    }

    /** Whether a group belongs under a roof or in the Nether, so having no sky over you does not muffle it. */
    public static boolean underCover(String place) {
        return place != null && (place.endsWith("caves") || place.equals("deep_dark") || place.startsWith("nether")
                || place.equals("soul_sand_valley") || place.endsWith("_forest") && !place.equals("dark_forest")
                || place.equals("basalt_deltas") || place.equals("undergarden"));
    }

    /** The sound that runs all the time in a group. */
    public static String bed(String place, boolean night) {
        return DAY_AND_NIGHT.contains(place) ? place + (night ? "_night" : "_day") : place;
    }

    /** The one-off calls that can be heard in a group now. */
    public static List<String> calls(String place, boolean night) {
        Time now = night ? Time.NIGHT : Time.DAY;
        return CALLS.getOrDefault(place, List.of()).stream()
                .filter(call -> call.time() == Time.ANY || call.time() == now).map(Call::sound).toList();
    }

    private static Emitter loop(String sound) {
        return new Emitter(sound, true, 0, Weather.ANY);
    }

    private static Emitter once(String sound, int seconds, Weather weather) {
        return new Emitter(sound, false, seconds, weather);
    }

    /** What a block sounds like, by its name without the mod id; null for a silent one. {@code lit} is its flame. */
    public static Emitter block(String name, boolean lit) {
        switch (name) {
            case "torch", "wall_torch", "copper_torch", "copper_wall_torch":
                return loop("torch");
            case "soul_torch", "soul_wall_torch":
                return loop("soul_torch");
            case "campfire":
                return lit ? loop("campfire") : null;
            case "soul_campfire":
                return lit ? loop("soul_campfire") : null;
            case "furnace":
                return lit ? loop("furnace") : null;
            case "blast_furnace":
                return lit ? loop("blast_furnace") : null;
            case "smoker":
                return lit ? loop("smoker") : null;
            case "magma_block":
                return loop("magma");
            case "lava":
                return loop("lava");
            case "brewing_stand":
                return loop("brewing_stand");
            case "enchanting_table":
                return loop("enchanting_table");
            case "beacon":
                return loop("beacon");
            case "nether_portal":
                return loop("portal");
            case "bee_nest", "beehive":
                return loop("bee_nest");
            case "water":
                return loop("water_lap");
            case "sculk", "sculk_catalyst", "sculk_shrieker", "sculk_sensor":
                return loop("sculk");
            case "end_rod":
                return loop("end_rod");
            case "grindstone":
                return once("grindstone", 40, Weather.ANY);
            case "barrel":
                return once("barrel", 40, Weather.ANY);
            case "water_cauldron":
                return once("cauldron_drip", 6, Weather.ANY);
            case "amethyst_cluster", "budding_amethyst":
                return once("amethyst", 10, Weather.ANY);
            case "ice", "packed_ice", "blue_ice":
                return once("ice_creak", 30, Weather.ANY);
            default:
                break;
        }
        if (name.endsWith("candle") || name.endsWith("candle_cake")) {
            return lit ? loop("candle") : null;
        }
        if (name.equals("lantern") || name.equals("soul_lantern") || name.endsWith("copper_lantern")) {
            return loop("lantern");
        }
        if (name.endsWith("_trapdoor")) {
            return once("trapdoor_rattle", 14, Weather.THUNDER);
        }
        if (name.endsWith("_door")) {
            return once("door_rattle", 10, Weather.THUNDER);
        }
        if (name.endsWith("_fence_gate")) {
            return once("gate_rattle", 14, Weather.THUNDER);
        }
        if (name.endsWith("glass_pane")) {
            return once("pane_rattle", 16, Weather.THUNDER);
        }
        if (name.equals("chain") || name.endsWith("_chain")) {
            return once("chain", 14, Weather.RAIN);
        }
        if (name.endsWith("hanging_sign")) {
            return once("sign_squeak", 10, Weather.RAIN);
        }
        if (name.endsWith("_banner")) {
            return once("banner", 10, Weather.RAIN);
        }
        if (name.endsWith("_leaves")) {
            return once("leaves", 8, Weather.RAIN);
        }
        return null;
    }

    /** How rain sounds on a roof made of this block. */
    public static String roof(String name) {
        if (name.contains("glass")) {
            return "rain_glass";
        }
        if (name.contains("copper") || name.equals("iron_block")) {
            return "rain_copper";
        }
        return has(name, "planks", "_log", "_wood", "oak_", "spruce_", "birch_", "jungle_", "acacia_", "mangrove_",
                "cherry_", "bamboo_", "crimson_", "warped_") ? "rain_wood" : "rain_stone";
    }

    /** The vanilla sound one of our block sounds takes the place of, or null. */
    public static String replaced(String id) {
        return switch (id) {
            case "minecraft:block.furnace.fire_crackle" -> "furnace";
            case "minecraft:block.blastfurnace.fire_crackle" -> "blast_furnace";
            case "minecraft:block.smoker.smoke" -> "smoker";
            case "minecraft:block.campfire.crackle" -> "campfire";
            default -> null;
        };
    }
}
