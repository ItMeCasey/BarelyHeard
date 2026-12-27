package com.itmecasey.barelyheard.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The player's settings as a flat list of named options. Each loader stores them in its own config system by walking
 * {@link #options()}; changes made in game are written back through the saver.
 */
public final class Settings {
    public enum Kind { BOOL, INT, LIST }

    public record Option(String key, Kind kind, Object fallback, int min, int max) {
    }

    private static final Map<String, Option> OPTIONS = new LinkedHashMap<>();

    public static final String SOUND_VOLUMES = list("volume.sounds");
    public static final String FAMILY_VOLUMES = list("volume.families");
    public static final String MOD_VOLUMES = list("volume.mods");

    public static final String ENABLED = bool("visualizer.enabled", false);
    public static final String SHOW_ICON = bool("visualizer.icon", true);
    public static final String SHOW_DISTANCE = bool("visualizer.distance", true);
    public static final String SHOW_METERS = bool("visualizer.meters", false);
    public static final String SHOW_HEIGHT = bool("visualizer.height", true);
    public static final String SHOW_NAME = bool("visualizer.name", false);
    public static final String SHOW_HEADS = bool("visualizer.heads", true);
    public static final String SHOW_SILENCED = bool("visualizer.silenced", true);
    public static final String SHOW_OWN = bool("visualizer.own", false);

    public static final String OFFSET_X = number("visualizer.offsetX", 0, -4000, 4000);
    public static final String OFFSET_Y = number("visualizer.offsetY", 0, -4000, 4000);
    public static final String RADIUS = number("visualizer.radius", 60, 20, 200);
    public static final String THICKNESS = number("visualizer.thickness", 4, 1, 10);
    public static final String SCALE = number("visualizer.scale", 100, 50, 300);
    public static final String OPACITY = number("visualizer.opacity", 90, 10, 100);
    public static final String DURATION = number("visualizer.duration", 40, 5, 200);
    public static final String MARKERS = number("visualizer.markers", 8, 1, 32);
    public static final String MIN_VOLUME = number("visualizer.minVolume", 0, 0, 100);
    public static final String MAX_RANGE = number("visualizer.maxRange", 128, 4, 256);

    public static final String EFFECTS = bool("effects.enabled", false);
    public static final String EFFECT_STRENGTH = number("effects.strength", 100, 0, 100);
    public static final String EFFECTS_OFF = list("effects.off");
    public static final String OCCLUSION = bool("effects.occlusion", true);
    public static final String OCCLUSION_STRENGTH = number("effects.occlusionStrength", 100, 0, 100);
    public static final String AIR_ABSORPTION = bool("effects.airAbsorption", true);
    public static final String AIR_ABSORPTION_STRENGTH = number("effects.airAbsorptionStrength", 100, 0, 100);
    public static final String ROLLOFF = number("effects.rolloff", 135, 50, 300);
    public static final String HRTF = bool("effects.hrtf", true);
    public static final String SPEED_OF_SOUND = bool("effects.speedOfSound", true);
    public static final String SPEED_OF_SOUND_SCALE = number("effects.speedOfSoundScale", 100, 50, 200);

    public static final String AMBIENT = bool("ambient.biomes", false);
    public static final String AMBIENT_VOLUME = number("ambient.biomeVolume", 100, 0, 100);
    public static final String AMBIENT_OFF = list("ambient.biomesOff");
    public static final String BLOCK_SOUNDS = bool("ambient.blocks", false);
    public static final String BLOCKS_VOLUME = number("ambient.blockVolume", 100, 0, 100);
    public static final String BLOCKS_OFF = list("ambient.blocksOff");

    public static final String TYPE_STYLES = list("visualizer.types");
    public static final String SOUND_STYLES = list("visualizer.sounds");

    private static String add(String key, Kind kind, Object fallback, int min, int max) {
        OPTIONS.put(key, new Option(key, kind, fallback, min, max));
        return key;
    }

    private static String list(String key) {
        return add(key, Kind.LIST, List.of(), 0, 0);
    }

    private static String bool(String key, boolean fallback) {
        return add(key, Kind.BOOL, fallback, 0, 1);
    }

    private static String number(String key, int fallback, int min, int max) {
        return add(key, Kind.INT, fallback, min, max);
    }

    public static List<Option> options() {
        return new ArrayList<>(OPTIONS.values());
    }

    private final Map<String, Object> values = new LinkedHashMap<>();
    private Runnable saver = () -> {
    };
    private final Map<String, Map<String, String>> maps = new LinkedHashMap<>();
    private int revision;

    public void saver(Runnable saver) {
        this.saver = saver;
    }

    /** Goes up on every change, so anything derived from the settings knows when to look again. */
    public int revision() {
        return revision;
    }

    /** Takes a value as read from the config; a wrong type or an out of range number falls back or is clamped. */
    public void load(String key, Object value) {
        Option option = OPTIONS.get(key);
        if (option == null) {
            return;
        }
        switch (option.kind()) {
            case BOOL -> values.put(key, value instanceof Boolean b ? b : option.fallback());
            case INT -> values.put(key, value instanceof Number n
                    ? Math.max(option.min(), Math.min(option.max(), n.intValue())) : option.fallback());
            case LIST -> {
                List<String> strings = new ArrayList<>();
                if (value instanceof List<?> list) {
                    list.forEach(entry -> strings.add(String.valueOf(entry)));
                }
                values.put(key, List.copyOf(strings));
            }
        }
        maps.remove(key);
        revision++;
    }

    public Object raw(String key) {
        Object value = values.get(key);
        return value != null ? value : OPTIONS.get(key).fallback();
    }

    public void set(String key, Object value) {
        load(key, value);
        saver.run();
    }

    public boolean on(String key) {
        return (Boolean) raw(key);
    }

    public void toggle(String key) {
        set(key, !on(key));
    }

    public int number(String key) {
        return (Integer) raw(key);
    }

    /** A list option of "name=value" entries as a map. */
    public Map<String, String> map(String key) {
        Map<String, String> cached = maps.get(key);
        if (cached != null) {
            return cached;
        }
        Map<String, String> map = new LinkedHashMap<>();
        for (Object entry : (List<?>) raw(key)) {
            String text = (String) entry;
            int split = text.indexOf('=');
            if (split > 0) {
                map.put(text.substring(0, split), text.substring(split + 1));
            }
        }
        cached = java.util.Collections.unmodifiableMap(map);
        maps.put(key, cached);
        return cached;
    }

    /** Sets one entry of a map option; null removes it. */
    public void put(String key, String name, String value) {
        Map<String, String> map = new LinkedHashMap<>(map(key));
        if (value == null) {
            map.remove(name);
        } else {
            map.put(name, value);
        }
        List<String> entries = new ArrayList<>();
        map.forEach((k, v) -> entries.add(k + "=" + v));
        set(key, entries);
    }
}
