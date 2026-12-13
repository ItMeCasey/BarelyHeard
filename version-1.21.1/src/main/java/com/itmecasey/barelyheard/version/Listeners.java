package com.itmecasey.barelyheard.version;

import net.minecraft.client.sounds.SoundEventListener;

final class Listeners {
    private Listeners() {
    }

    static SoundEventListener of(Mc.OnSound onSound) {
        return onSound::play;
    }
}
