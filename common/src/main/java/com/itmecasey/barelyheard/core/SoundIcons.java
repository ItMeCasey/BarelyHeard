package com.itmecasey.barelyheard.core;

import java.util.List;

/**
 * The picture for a sound, read from its name: most names are built as what.thing.action, so the action picks it and a few
 * well known things override it. A name that says nothing gets its kind's picture.
 */
public final class SoundIcons {
    /** Every picture a name can lead to, on top of the kinds' own. */
    public static final List<String> NAMES = List.of("break", "place", "hit", "footsteps", "fall", "hurt", "death",
            "attack", "jump", "splash", "eat", "open", "close", "click", "equip", "anvil", "bell", "xp", "pickup",
            "explosion", "fire", "liquid", "lava", "portal", "thunder", "weather", "cave", "projectile", "firework",
            "bobber", "boat", "vehicle");

    private SoundIcons() {
    }

    public static String of(String id, SoundKind kind) {
        String found = find(id.substring(id.indexOf(':') + 1).split("\\."));
        return found != null ? found : kind.key();
    }

    private static String find(String[] parts) {
        String last = parts[parts.length - 1];
        if (has(parts, "experience") || has(parts, "levelup")) {
            return "xp";
        }
        if (has(parts, "pickup")) {
            return "pickup";
        }
        if (has(parts, "thunder")) {
            return "thunder";
        }
        if (has(parts, "explode")) {
            return "explosion";
        }
        if (has(parts, "firework")) {
            return "firework";
        }
        if (has(parts, "portal") || has(parts, "teleport")) {
            return "portal";
        }
        if (has(parts, "rain")) {
            return "weather";
        }
        if (parts[0].equals("ambient") && has(parts, "cave")) {
            return "cave";
        }
        if (has(parts, "lava")) {
            return "lava";
        }
        if (is(parts, "fire") || is(parts, "campfire") || is(parts, "firecharge") || is(parts, "flintandsteel")
                || last.startsWith("fire_")) {
            return "fire";
        }
        if (has(parts, "anvil") || has(parts, "smithing")) {
            return "anvil";
        }
        if (is(parts, "bell") || has(parts, "note_block")) {
            return "bell";
        }
        if (has(parts, "fishing_bobber")) {
            return "bobber";
        }
        if (has(parts, "boat")) {
            return "boat";
        }
        if (has(parts, "minecart")) {
            return "vehicle";
        }
        if (is(parts, "arrow") || last.startsWith("shoot") || last.startsWith("throw")) {
            return "projectile";
        }
        if (has(parts, "splash") || has(parts, "swim")) {
            return "splash";
        }
        if (is(parts, "water") || is(parts, "underwater") || has(parts, "bucket")) {
            return "liquid";
        }
        for (int i = parts.length - 1; i > 0; i--) {
            String part = parts[i];
            if (part.startsWith("eat") || part.startsWith("drink") || part.startsWith("burp")) {
                return "eat";
            }
            if (part.startsWith("open")) {
                return "open";
            }
            if (part.startsWith("close")) {
                return "close";
            }
            if (part.startsWith("click") || part.startsWith("press")) {
                return "click";
            }
            if (part.startsWith("equip") || part.startsWith("unequip")) {
                return "equip";
            }
            if (part.startsWith("break")) {
                return "break";
            }
            if (part.startsWith("place")) {
                return "place";
            }
            if (part.equals("hit")) {
                return "hit";
            }
            if (part.startsWith("step")) {
                return "footsteps";
            }
            if (part.endsWith("fall") || part.endsWith("land")) {
                return "fall";
            }
            if (part.startsWith("hurt")) {
                return "hurt";
            }
            if (part.startsWith("death")) {
                return "death";
            }
            if (part.startsWith("attack")) {
                return "attack";
            }
            if (part.startsWith("jump")) {
                return "jump";
            }
        }
        return null;
    }

    private static boolean is(String[] parts, String word) {
        for (String part : parts) {
            if (part.equals(word)) {
                return true;
            }
        }
        return false;
    }

    /** Whether any part of the name contains the word. */
    private static boolean has(String[] parts, String word) {
        for (String part : parts) {
            if (part.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
