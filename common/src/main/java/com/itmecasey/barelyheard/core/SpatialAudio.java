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
        return compute(distance, occlusion, roomLevel, roomHighs, strength, 1.0F, 1.0F, 1.35F);
    }

    /** Computes OpenAL spatial parameters with individual occlusion, air-absorption, and rolloff controls. */
    public static Params compute(double distance, double occlusion, float roomLevel, float roomHighs, float strength,
            float occlusionStrength, float airAbsorptionStrength, float rolloffFactor) {
        double d = Math.max(0.0, Double.isFinite(distance) ? distance : 0.0);
        double occ = clamp(Double.isFinite(occlusion) ? occlusion : 0.0, 0.0, 1.0);
        float s = (float) clamp(Float.isFinite(strength) ? strength : 1.0F, 0.0, 1.0);
        float occS = (float) clamp(Float.isFinite(occlusionStrength) ? occlusionStrength : 1.0F, 0.0, 1.0);
        float airS = (float) clamp(Float.isFinite(airAbsorptionStrength) ? airAbsorptionStrength : 1.0F, 0.0, 1.0);
        float baseRolloff = (float) clamp(Float.isFinite(rolloffFactor) ? rolloffFactor : 1.0F, 0.5, 3.0);

        if (s <= 0.001F) {
            return new Params(1.0F, 1.0F, 1.0F);
        }

        // Gentle exponential air absorption so distant shots/steps lose sharp highs naturally.
        double airRaw = Math.exp(-Math.max(0.0, d - 6.0) * 0.018);
        double airHf = 1.0 + (airRaw - 1.0) * airS;
        // Wall/door/floor occlusion heavily attenuates highs and moderately reduces overall volume.
        double occGain = 1.0 - occ * 0.62 * occS;
        double occHf = 1.0 - occ * 0.88 * occS;

        double targetGain = roomLevel * occGain;
        double targetHf = roomHighs * airHf * occHf;

        float gain = (float) clamp(1.0 + (targetGain - 1.0) * s, 0.12, 1.0);
        float gainHf = (float) clamp(1.0 + (targetHf - 1.0) * s, 0.06, 1.0);
        float rolloff = (float) clamp(1.0 + (baseRolloff - 1.0) * s, 0.5, 3.0);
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
