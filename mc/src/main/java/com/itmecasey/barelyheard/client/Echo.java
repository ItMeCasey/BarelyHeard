package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.core.SpatialAudio;
import com.itmecasey.barelyheard.core.Surroundings;
import java.nio.IntBuffer;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;
import org.lwjgl.openal.SOFTHRTF;
import org.lwjgl.system.MemoryStack;
import org.slf4j.LoggerFactory;

/**
 * Room reverb plus per-sound spatial audio (wall occlusion, distance air-absorption,
 * natural rolloff, and OpenAL Soft HRTF) running on the OpenAL sound thread.
 */
public final class Echo {
    private static final int MAX_CACHE = 1024;
    private static final ConcurrentHashMap<Long, Float> OCCLUSION_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, Integer> SOURCE_FILTERS = new ConcurrentHashMap<>();

    private static int effect;
    private static int slot;
    private static int filter;
    private static boolean unsupported;
    private static volatile boolean hrtfChecked;
    private static boolean loggedOccluded;
    private static int errorLogs;
    private static volatile float[] current = plain();
    private static volatile float strength = 1.0F;
    private static volatile float occlusionStrength = 1.0F;
    private static volatile float airAbsorptionStrength = 1.0F;
    private static volatile float rolloffFactor = 1.35F;
    private static volatile boolean hrtfEnabled = true;
    private static volatile float listenerX;
    private static volatile float listenerY;
    private static volatile float listenerZ;
    private static volatile boolean on;
    private static final float[] SOURCE_POS = new float[3];
    private static int applyCount;

    private Echo() {
    }

    /** Tail, echo, delay, brightness, level, highs. */
    static float[] plain() {
        return new float[] {0.1F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F};
    }

    static float[] target(Surroundings place, float amount) {
        float[] plain = plain();
        return new float[] {Math.max(0.1F, place.decay), place.echo * amount, place.delay,
                mix(plain[3], place.brightness, amount), mix(plain[4], place.level, amount),
                mix(plain[5], place.highs, amount)};
    }

    private static float mix(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    /** Returns whether any spatial audio or room reverb effect is currently active. */
    static boolean active() {
        return on;
    }

    /** Updates the listener ear position and individual spatial-audio controls from the client thread. */
    public static void setListener(double x, double y, double z, float effectStrength,
            float occStrength, float airStrength, float rolloff, boolean wantHrtf) {
        listenerX = (float) x;
        listenerY = (float) y;
        listenerZ = (float) z;
        strength = Math.max(0.0F, Math.min(1.0F, effectStrength));
        occlusionStrength = Math.max(0.0F, Math.min(1.0F, occStrength));
        airAbsorptionStrength = Math.max(0.0F, Math.min(1.0F, airStrength));
        rolloffFactor = Math.max(0.5F, Math.min(3.0F, rolloff));
        if (hrtfEnabled != wantHrtf) {
            hrtfEnabled = wantHrtf;
            hrtfChecked = false;
        }
        float[] vals = current;
        on = SpatialAudio.hasEffects(strength, vals[1], vals[4], vals[5]);
    }

    /** Records a raycasted wall-occlusion value [0..1] for a quantized world position. */
    public static void recordOcclusion(double x, double y, double z, float occlusion) {
        if (OCCLUSION_CACHE.size() >= MAX_CACHE) {
            OCCLUSION_CACHE.clear();
        }
        // Quantize using float cast so the cache key always matches OpenAL's float AL_POSITION.
        OCCLUSION_CACHE.put(packPos((int) Math.floor((float) x), (int) Math.floor((float) y), (int) Math.floor((float) z)),
                Math.max(0.0F, Math.min(1.0F, occlusion)));
    }

    private static long packPos(int x, int y, int z) {
        return (((long) x & 0x3FFFFFFL) << 38) | (((long) z & 0x3FFFFFFL) << 12) | ((long) y & 0xFFFL);
    }

    /** Takes the new room numbers; runs on the sound thread. */
    static void update(float[] values) {
        current = values;
        on = SpatialAudio.hasEffects(strength, values[1], values[4], values[5]);
        if (unsupported || !ready()) {
            return;
        }
        if (!hrtfChecked) {
            tryEnableHrtf();
        }
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, values[0]);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, Math.min(1.0F, values[1]));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, Math.min(0.3F, values[2]));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, Math.min(0.1F, values[2]));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAINHF, values[3]);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_GAIN, 0.4F);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_GAIN, 1.3F);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_ROOM_ROLLOFF_FACTOR, 1.0F);
        EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
        EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, values[4]);
        EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, values[5]);
        AL10.alGetError();
    }

    private static void tryEnableHrtf() {
        if (hrtfChecked) {
            return;
        }
        hrtfChecked = true;
        try {
            long context = org.lwjgl.openal.ALC10.alcGetCurrentContext();
            if (context == 0L) {
                return;
            }
            long device = ALC10.alcGetContextsDevice(context);
            if (device == 0L || !ALC10.alcIsExtensionPresent(device, "ALC_SOFT_HRTF")) {
                LoggerFactory.getLogger("barelyheard").info("Spatial audio: ALC_SOFT_HRTF not supported on this device");
                return;
            }
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer attrs = stack.ints(SOFTHRTF.ALC_HRTF_SOFT, hrtfEnabled ? ALC10.ALC_TRUE : ALC10.ALC_FALSE, 0);
                boolean ok = SOFTHRTF.alcResetDeviceSOFT(device, attrs);
                int status = ALC10.alcGetInteger(device, SOFTHRTF.ALC_HRTF_STATUS_SOFT);
                LoggerFactory.getLogger("barelyheard").info("Spatial audio: EFX ready, HRTF wanted={} reset={} status={}", hrtfEnabled, ok, status);
            }
        } catch (Throwable t) {
            LoggerFactory.getLogger("barelyheard").debug("Spatial audio: HRTF probe skipped: {}", t.getMessage());
        }
    }

    /** Makes the shared OpenAL objects, again if the audio device changed under them. */
    private static boolean ready() {
        if (effect != 0 && EXTEfx.alIsEffect(effect)) {
            return true;
        }
        SOURCE_FILTERS.clear();
        AL10.alGetError();
        tryEnableHrtf();
        effect = EXTEfx.alGenEffects();
        EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB);
        slot = EXTEfx.alGenAuxiliaryEffectSlots();
        filter = EXTEfx.alGenFilters();
        EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
        if (AL10.alGetError() != AL10.AL_NO_ERROR) {
            unsupported = true;
            LoggerFactory.getLogger("barelyheard").warn("This audio device cannot do reverb; effects are off");
            return false;
        }
        LoggerFactory.getLogger("barelyheard").info("Spatial audio: EFX initialized (effect={}, slot={}, filter={})",
                effect, slot, filter);
        update(current);
        return true;
    }

    private static int sourceFilter(int source) {
        Integer existing = SOURCE_FILTERS.get(source);
        if (existing != null && EXTEfx.alIsFilter(existing)) {
            return existing;
        }
        int f = EXTEfx.alGenFilters();
        EXTEfx.alFilteri(f, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
        if (AL10.alGetError() != AL10.AL_NO_ERROR || f == 0) {
            return filter;
        }
        SOURCE_FILTERS.put(source, f);
        return f;
    }

    private static void pruneFilters() {
        Iterator<Map.Entry<Integer, Integer>> it = SOURCE_FILTERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> e = it.next();
            if (!AL10.alIsSource(e.getKey())) {
                if (EXTEfx.alIsFilter(e.getValue())) {
                    EXTEfx.alDeleteFilters(e.getValue());
                }
                it.remove();
            }
        }
        AL10.alGetError();
    }

    /** Applies room reverb plus per-source wall occlusion, distance air absorption, and rolloff. */
    public static void apply(int source) {
        if (unsupported || !on && effect == 0 || !ready()) {
            return;
        }
        if (!hrtfChecked) {
            tryEnableHrtf();
        }
        if ((++applyCount & 63) == 0 && SOURCE_FILTERS.size() > 32) {
            pruneFilters();
        }
        boolean positional = AL10.alGetSourcei(source, AL10.AL_SOURCE_RELATIVE) != AL10.AL_TRUE;
        if (!on || !positional) {
            AL10.alSourcef(source, AL10.AL_ROLLOFF_FACTOR, 1.0F);
            AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
            AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, EXTEfx.AL_EFFECTSLOT_NULL, 0,
                    EXTEfx.AL_FILTER_NULL);
            AL10.alGetError();
            return;
        }

        AL10.alGetSourcefv(source, AL10.AL_POSITION, SOURCE_POS);
        double dx = SOURCE_POS[0] - listenerX;
        double dy = SOURCE_POS[1] - listenerY;
        double dz = SOURCE_POS[2] - listenerZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float occ = OCCLUSION_CACHE.getOrDefault(packPos((int) Math.floor(SOURCE_POS[0]), (int) Math.floor(SOURCE_POS[1]), (int) Math.floor(SOURCE_POS[2])), 0.0F);
        float[] vals = current;
        SpatialAudio.Params params = SpatialAudio.compute(distance, occ, vals[4], vals[5], strength,
                occlusionStrength, airAbsorptionStrength, rolloffFactor);

        int f = sourceFilter(source);
        EXTEfx.alFilterf(f, EXTEfx.AL_LOWPASS_GAIN, params.gain());
        EXTEfx.alFilterf(f, EXTEfx.AL_LOWPASS_GAINHF, params.gainHf());
        AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, f);
        AL10.alSourcef(source, AL10.AL_ROLLOFF_FACTOR, params.rolloff());
        if (SpatialAudio.hasReverb(vals[1])) {
            // Ensure the wet reverb send attenuates with source distance and filter it so occluded sounds don't leak bright reverb.
            AL10.alSourcei(source, EXTEfx.AL_AUXILIARY_SEND_FILTER_GAIN_AUTO, AL10.AL_TRUE);
            AL10.alSourcei(source, EXTEfx.AL_AUXILIARY_SEND_FILTER_GAINHF_AUTO, AL10.AL_TRUE);
            AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, slot, 0, f);
        } else {
            AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, EXTEfx.AL_EFFECTSLOT_NULL, 0,
                    EXTEfx.AL_FILTER_NULL);
        }
        int err = AL10.alGetError();
        if (err != AL10.AL_NO_ERROR && errorLogs < 5) {
            errorLogs++;
            LoggerFactory.getLogger("barelyheard").warn("Spatial audio: OpenAL error {} applying filter {} to source {} (occ={}, gain={}, gainHf={})",
                    err, f, source, occ, params.gain(), params.gainHf());
        } else if (!loggedOccluded && occ > 0.05F) {
            loggedOccluded = true;
            LoggerFactory.getLogger("barelyheard").info("Spatial audio: occluded source {} at dist={} occ={} -> gain={}, gainHf={}, rolloff={} (filter={})",
                    source, String.format("%.1f", distance), String.format("%.2f", occ),
                    String.format("%.2f", params.gain()), String.format("%.2f", params.gainHf()),
                    String.format("%.2f", params.rolloff()), f);
        }
    }
}
