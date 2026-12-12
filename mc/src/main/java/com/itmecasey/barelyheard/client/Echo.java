package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.core.Surroundings;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.EXTEfx;
import org.slf4j.LoggerFactory;

/**
 * The reverb and muffling themselves, with OpenAL's effects extension. Everything here runs on the sound thread. One
 * reverb and one low pass filter are shared by every sound that comes from somewhere in the world.
 */
public final class Echo {
    private static int effect;
    private static int slot;
    private static int filter;
    private static boolean unsupported;
    private static float[] current = plain();
    private static boolean on;

    private Echo() {
    }

    /** Tail, echo, delay, brightness, level, highs. */
    static float[] plain() {
        return new float[] {0.1F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F};
    }

    static float[] target(Surroundings place, float strength) {
        float[] plain = plain();
        return new float[] {Math.max(0.1F, place.decay), place.echo * strength, place.delay,
                mix(plain[3], place.brightness, strength), mix(plain[4], place.level, strength),
                mix(plain[5], place.highs, strength)};
    }

    private static float mix(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    /** Takes the new numbers; false means nothing is to be done to any sound. */
    static void update(float[] values) {
        current = values;
        on = values[1] > 0.005F || values[4] < 0.995F || values[5] < 0.995F;
        if (unsupported || !ready()) {
            return;
        }
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, values[0]);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, Math.min(1.0F, values[1]));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, Math.min(0.3F, values[2]));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, Math.min(0.1F, values[2]));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAINHF, values[3]);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_GAIN, 0.4F);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_GAIN, 1.3F);
        EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
        EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, values[4]);
        EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, values[5]);
        AL10.alGetError();
    }

    /** Makes the objects, again if the audio device changed under them. */
    private static boolean ready() {
        if (effect != 0 && EXTEfx.alIsEffect(effect)) {
            return true;
        }
        AL10.alGetError();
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
        update(current);
        return true;
    }

    /** Puts the effects on one source, or takes them off it. Music and interface sounds are left alone. */
    public static void apply(int source) {
        if (unsupported || !on && effect == 0 || !ready()) {
            return;
        }
        boolean wanted = on && AL10.alGetSourcei(source, AL10.AL_SOURCE_RELATIVE) != AL10.AL_TRUE;
        AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, wanted ? filter : EXTEfx.AL_FILTER_NULL);
        AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, wanted ? slot : EXTEfx.AL_EFFECTSLOT_NULL, 0,
                EXTEfx.AL_FILTER_NULL);
        AL10.alGetError();
    }
}
