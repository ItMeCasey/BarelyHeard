package com.itmecasey.barelyheard.core;

import java.util.Locale;

/** What sort of thing made a sound, which picks its marker's icon and color. */
public enum SoundKind {
    FOOTSTEPS(0xFFE8E8E8),
    HOSTILE(0xFFFF4B4B),
    FRIENDLY(0xFF6FE06F),
    PLAYERS(0xFF4BC8FF),
    EXPLOSION(0xFFFF9A2E),
    CONTAINER(0xFFFFD84B),
    BLOCKS(0xFFC9A57A),
    LIQUID(0xFF4B7BFF),
    PROJECTILE(0xFFE070FF),
    VEHICLE(0xFF9FB4C7),
    WEATHER(0xFF8FD8E8),
    AMBIENT(0xFF9A8FD8),
    OTHER(0xFFB0B0B0);

    public final int color;

    SoundKind(int color) {
        this.color = color;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** From the sound's id and the name of its vanilla volume category. */
    public static SoundKind of(String id, String category) {
        String path = "." + id.substring(id.indexOf(':') + 1) + ".";
        if (path.contains(".step.")) {
            return FOOTSTEPS;
        }
        if (path.contains("explode") || path.contains("explosion")) {
            return EXPLOSION;
        }
        if (has(path, "chest", "barrel", "shulker_box", "door", "trapdoor", "fence_gate")) {
            return CONTAINER;
        }
        if (has(path, "arrow", "trident", "crossbow", ".bow.", "projectile", ".throw.")) {
            return PROJECTILE;
        }
        if (has(path, "minecart", ".boat.")) {
            return VEHICLE;
        }
        if (has(path, "water", "lava", "bucket", "splash", ".swim.")) {
            return LIQUID;
        }
        return switch (category.toLowerCase(Locale.ROOT)) {
            case "hostile" -> HOSTILE;
            case "neutral" -> FRIENDLY;
            case "players" -> PLAYERS;
            case "weather" -> WEATHER;
            case "blocks" -> BLOCKS;
            case "ambient" -> AMBIENT;
            default -> OTHER;
        };
    }

    private static boolean has(String path, String... words) {
        for (String word : words) {
            if (path.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
