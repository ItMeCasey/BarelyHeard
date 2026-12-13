package com.itmecasey.barelyheard.script;

/** What a {@code soundHeard} listener receives. */
public record SoundEvent(String id, String category, double x, double y, double z) {
}
