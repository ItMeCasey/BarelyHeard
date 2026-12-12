package com.itmecasey.barelyheard.core;

import java.util.Map;

/** How loud the player wants a sound, as a percentage of normal. */
public final class Volumes {
    public static final int NORMAL = 100;
    public static final int MAX = 200;

    public enum Scope {
        SOUND(Settings.SOUND_VOLUMES),
        FAMILY(Settings.FAMILY_VOLUMES),
        MOD(Settings.MOD_VOLUMES);

        public final String key;

        Scope(String key) {
            this.key = key;
        }

        /** The name this scope files a sound id under. */
        public String of(String id) {
            return switch (this) {
                case SOUND -> id;
                case FAMILY -> family(id);
                case MOD -> id.substring(0, Math.max(0, id.indexOf(':')));
            };
        }
    }

    private Volumes() {
    }

    /**
     * The group a sound belongs to: {@code minecraft:entity.villager.ambient} is in {@code minecraft:entity.villager}.
     */
    public static String family(String id) {
        int colon = id.indexOf(':');
        String[] parts = id.substring(colon + 1).split("\\.");
        int keep = parts.length >= 3 ? 2 : 1;
        return id.substring(0, colon + 1) + String.join(".", java.util.Arrays.copyOf(parts, keep));
    }

    public static Integer get(Settings settings, Scope scope, String name) {
        String value = settings.map(scope.key).get(name);
        if (value == null) {
            return null;
        }
        try {
            return Math.max(0, Math.min(MAX, Integer.parseInt(value.trim())));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Sets a slider; null removes it. */
    public static void set(Settings settings, Scope scope, String name, Integer percent) {
        settings.put(scope.key, name, percent == null ? null : Integer.toString(Math.max(0, Math.min(MAX, percent))));
    }

    /** Removes every slider that touches the sound, its own, its group's and its mod's, so it plays at normal. */
    public static void reset(Settings settings, String id) {
        for (Scope scope : Scope.values()) {
            set(settings, scope, scope.of(id), null);
        }
    }

    /** The lowest of the sliders set for the sound, its family and its mod; 100 if none is set. */
    public static int percent(Settings settings, String id) {
        Integer lowest = null;
        for (Scope scope : Scope.values()) {
            Map<String, String> map = settings.map(scope.key);
            if (map.isEmpty()) {
                continue;
            }
            Integer value = get(settings, scope, scope.of(id));
            if (value != null && (lowest == null || value < lowest)) {
                lowest = value;
            }
        }
        return lowest == null ? NORMAL : lowest;
    }
}
