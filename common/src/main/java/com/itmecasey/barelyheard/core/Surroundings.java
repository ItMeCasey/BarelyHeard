package com.itmecasey.barelyheard.core;

import java.util.Locale;

/**
 * The kinds of place a listener can be in, and how each sounds. Reverb is a tail length in seconds, how loud the echo is,
 * how long until the first of it arrives and how bright it stays; muffling is what is left of the sound and its highs.
 */
public enum Surroundings {
    OPEN(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F),
    ROOM(0.6F, 0.18F, 0.005F, 0.8F, 1.0F, 1.0F),
    PADDED_ROOM(0.2F, 0.05F, 0.003F, 0.3F, 0.95F, 0.55F),
    HALL(2.2F, 0.3F, 0.02F, 0.75F, 1.0F, 0.95F),
    CAVE(2.8F, 0.45F, 0.015F, 0.6F, 1.0F, 0.85F),
    CAVERN(5.5F, 0.55F, 0.04F, 0.55F, 1.0F, 0.85F),
    DEEP_DARK(8.0F, 0.6F, 0.06F, 0.3F, 0.95F, 0.55F),
    CANYON(2.4F, 0.22F, 0.09F, 0.7F, 1.0F, 1.0F),
    MOUNTAINS(3.0F, 0.14F, 0.12F, 0.6F, 1.0F, 0.95F),
    FOREST(0.8F, 0.12F, 0.02F, 0.45F, 1.0F, 0.8F),
    SNOW(0.3F, 0.04F, 0.005F, 0.3F, 0.95F, 0.6F),
    POWDER_SNOW(0.2F, 0.05F, 0.002F, 0.1F, 0.6F, 0.12F),
    NETHER(3.5F, 0.3F, 0.03F, 0.45F, 0.95F, 0.7F),
    END(7.0F, 0.4F, 0.08F, 0.85F, 1.0F, 0.9F),
    UNDERWATER(1.5F, 0.55F, 0.008F, 0.15F, 0.75F, 0.08F),
    LAVA(0.9F, 0.4F, 0.008F, 0.1F, 0.55F, 0.04F);

    /** What the client found around the listener. Fractions are of the rays sent out that hit something. */
    public record Probe(boolean lava, boolean underwater, boolean powderSnow, boolean sky, double enclosed,
                        double distance, double natural, double wool, double leaves, boolean snowy, boolean nether,
                        boolean end, boolean deepDark, int height) {
    }

    public final float decay;
    public final float echo;
    public final float delay;
    public final float brightness;
    public final float level;
    public final float highs;

    Surroundings(float decay, float echo, float delay, float brightness, float level, float highs) {
        this.decay = decay;
        this.echo = echo;
        this.delay = delay;
        this.brightness = brightness;
        this.level = level;
        this.highs = highs;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Surroundings of(Probe probe) {
        if (probe.lava()) {
            return LAVA;
        }
        if (probe.underwater()) {
            return UNDERWATER;
        }
        if (probe.powderSnow()) {
            return POWDER_SNOW;
        }
        if (probe.deepDark()) {
            return DEEP_DARK;
        }
        if (probe.end()) {
            return END;
        }
        if (probe.nether()) {
            return NETHER;
        }
        if (!probe.sky() && probe.enclosed() >= 0.75) {
            if (probe.wool() >= 0.25) {
                return PADDED_ROOM;
            }
            if (probe.natural() >= 0.5) {
                return probe.distance() > 9 ? CAVERN : CAVE;
            }
            return probe.distance() > 9 ? HALL : ROOM;
        }
        if (probe.leaves() >= 0.2) {
            return FOREST;
        }
        if (probe.snowy()) {
            return SNOW;
        }
        if (probe.sky() && probe.enclosed() >= 0.55 && probe.distance() > 6 && probe.natural() >= 0.4) {
            return CANYON;
        }
        if (probe.sky() && probe.height() >= 120) {
            return MOUNTAINS;
        }
        return OPEN;
    }
}
