package com.itmecasey.barelyheard.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** A sound that runs until told otherwise, easing toward the loudness it is given and ending once it reaches silence. */
final class LoopSound extends AbstractTickableSoundInstance {
    private static final float STEP = 0.015F;
    private static final float SILENT = 0.001F;

    /** The loudness to ease toward. */
    float target;

    private LoopSound(SoundEvent event, SoundSource source) {
        super(event, source, SoundInstance.createUnseededRandom());
        looping = true;
        delay = 0;
        volume = SILENT;
    }

    /** Heard everywhere at once, like the air of a biome. */
    static LoopSound around(SoundEvent event) {
        LoopSound sound = new LoopSound(event, SoundSource.AMBIENT);
        sound.relative = true;
        sound.attenuation = SoundInstance.Attenuation.NONE;
        return sound;
    }

    static LoopSound at(SoundEvent event, double x, double y, double z) {
        LoopSound sound = new LoopSound(event, SoundSource.BLOCKS);
        sound.x = x;
        sound.y = y;
        sound.z = z;
        return sound;
    }

    @Override
    public void tick() {
        volume += Math.max(-STEP, Math.min(STEP, target - volume));
        if (target <= 0 && volume <= SILENT) {
            stop();
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
