package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.SoundKind;

/** How the player wants a sound or a kind of sound drawn: stored as {@code mode,color}. */
public final class Styles {
    public static final int DEFAULT = 0;
    public static final int ALWAYS = 1;
    public static final int NEVER = 2;

    /** A color of 0 means the built in one. */
    public record Style(int mode, int color) {
        public boolean always() {
            return mode == ALWAYS;
        }

        public boolean never() {
            return mode == NEVER;
        }
    }

    private static final Style PLAIN = new Style(DEFAULT, 0);

    private Styles() {
    }

    private static Style read(String text) {
        if (text == null) {
            return PLAIN;
        }
        String[] parts = text.split(",");
        try {
            return new Style(Integer.parseInt(parts[0]), parts.length > 1 ? Integer.parseInt(parts[1]) : 0);
        } catch (NumberFormatException e) {
            return PLAIN;
        }
    }

    public static Style sound(Settings settings, String id) {
        return read(settings.map(Settings.SOUND_STYLES).get(id));
    }

    public static Style kind(Settings settings, SoundKind kind) {
        return read(settings.map(Settings.TYPE_STYLES).get(kind.key()));
    }

    private static void write(Settings settings, String key, String name, Style style) {
        settings.put(key, name, style.equals(PLAIN) ? null : style.mode() + "," + style.color());
    }

    public static void sound(Settings settings, String id, Style style) {
        write(settings, Settings.SOUND_STYLES, id, style);
    }

    public static void kind(Settings settings, SoundKind kind, Style style) {
        write(settings, Settings.TYPE_STYLES, kind.key(), style);
    }
}
