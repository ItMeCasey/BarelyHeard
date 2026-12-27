package com.itmecasey.barelyheard.core;

/**
 * Pure math for per-sound spatial muffling: wall occlusion, distance air absorption,
 * and natural inverse-distance rolloff combined with the listener's room filter.
 */
public final class SpatialAudio {
    public record Params(float gain, float gainHf, float rolloff) {
    }

    private SpatialAudio() {
    }

    /** Computes combined OpenAL low-pass gain, high-frequency gain, and rolloff for one positional source. */
    public static Params compute(double distance, double occlusion, float roomLevel, float roomHighs, float strength) {
        double d = Math.max(0.0, Double.isFinite(distance) ? distance : 0.0);
        double occ = clamp(Double.isFinite(occlusion) ? occlusion : 0.0, 0.0, 1.0);
        float s = (float) clamp(Float.isFinite(strength) ? strength : 1.0F, 0.0, 1.0);

        if (s <= 0.001F) {
            return new Params(1.0F, 1.0F, 1.0F);
        }

        // Gentle exponential air absorption so distant shots/steps lose sharp highs naturally.
        double airHf = Math.exp(-Math.max(0.0, d - 6.0) * 0.018);
        // Wall/door/floor occlusion heavily attenuates highs and moderately reduces overall volume.
        double occGain = 1.0 - occ * 0.62;
        double occHf = 1.0 - occ * 0.88;

        double targetGain = roomLevel * occGain;
        double targetHf = roomHighs * airHf * occHf;

        float gain = (float) clamp(1.0 + (targetGain - 1.0) * s, 0.12, 1.0);
        float gainHf = (float) clamp(1.0 + (targetHf - 1.0) * s, 0.06, 1.0);
        // Slightly steeper rolloff than Minecraft's default makes close vs far separation unmistakable.
        float rolloff = (float) (1.0 + 0.35 * s);
        return new Params(gain, gainHf, rolloff);
    }

    /** Accumulates occlusion factor [0..1] along a ray from sound source to listener ears. */
    public static double occlusionStep(double current, boolean soft, boolean glass) {
        double add = soft ? 0.28 : glass ? 0.16 : 0.42;
        return clamp(current + add, 0.0, 1.0);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
