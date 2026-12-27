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
        // Wall/door/floor occlusion heavily attenuates both highs and overall volume (clearly audible per block).
        double occGain = Math.pow(0.14, occ * occS);
        double occHf = Math.pow(0.03, occ * occS);

        double targetGain = roomLevel * occGain;
        double targetHf = roomHighs * airHf * occHf;

        float gain = (float) clamp(1.0 + (targetGain - 1.0) * s, 0.10, 1.0);
        float gainHf = (float) clamp(1.0 + (targetHf - 1.0) * s, 0.04, 1.0);
        float rolloff = (float) clamp(1.0 + (baseRolloff - 1.0) * s, 0.5, 3.0);
        return new Params(gain, gainHf, rolloff);
    }

    /** Accumulates occlusion factor [0..1] along a ray from sound source to listener ears. */
    public static double occlusionStep(double current, boolean soft, boolean glass) {
        double add = soft ? 0.32 : glass ? 0.22 : 0.55;
        return clamp(current + add, 0.0, 1.0);
    }

    /** Eases direct wall occlusion slightly when an adjacent open doorway or window lets sound leak past. */
    public static double diffract(double center, double left, double right) {
        double openSide = Math.min(left, right);
        if (openSide < center) {
            return clamp(center * 0.75 + openSide * 0.25, 0.0, 1.0);
        }
        return clamp(center, 0.0, 1.0);
    }

    /** Speed-of-sound propagation delay in Minecraft ticks (20 ticks/s, ~343 m/s). */
    public static int delayTicks(double distance, float scale) {
        if (!Double.isFinite(distance) || distance <= 18.0 || !Float.isFinite(scale) || scale <= 0.0F) {
            return 0;
        }
        double ticks = (distance / 343.0) * 20.0 * scale;
        return (int) Math.min(40, Math.round(ticks));
    }

    /** Returns true when room reverb gain is high enough to attach the auxiliary reverb send. */
    public static boolean hasReverb(float reverbGain) {
        return Float.isFinite(reverbGain) && reverbGain > 0.005F;
    }

    /** Returns true when any room reverb, filter, or per-source spatial effect is active. */
    public static boolean hasEffects(float strength, float reverbGain, float roomLevel, float roomHighs) {
        return strength > 0.005F || hasReverb(reverbGain) || roomLevel < 0.995F || roomHighs < 0.995F;
    }

    /**
     * Returns true when active sound sources should have {@code Echo.apply} run this tick:
     * when room values changed, while effects are active (so newly started or moved sources get filtered),
     * or on the transition from active to inactive (so filters are detached cleanly).
     */
    public static boolean shouldApply(boolean valuesChanged, boolean active, boolean wasActive) {
        return valuesChanged || active || wasActive;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
