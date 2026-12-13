package com.itmecasey.barelyheard.version;

import net.minecraft.client.sounds.SoundEventListener;

final class Listeners {
    private Listeners() {
    }

    static SoundEventListener of(Mc.OnSound onSound) {
        // 1.20.1 does not say how far a sound carries, so work it out as the engine does
        return (sound, event) -> onSound.play(sound, event,
                Math.max(sound.getVolume(), 1.0F) * sound.getSound().getAttenuationDistance());
    }
}
