package com.itmecasey.barelyheard.mixin;

import com.itmecasey.barelyheard.client.Heard;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The player's sliders, mufflers, and speed-of-sound delay go in where the engine plays and scales sounds. */
@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Shadow
    private float calculateVolume(float volume, SoundSource source) {
        throw new AssertionError();
    }

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void barelyheard$delay(SoundInstance sound, CallbackInfo info) {
        if (Heard.delayIfDistant(sound)) {
            info.cancel();
        }
    }

    @Redirect(method = {"play", "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float barelyheard$volume(SoundEngine engine, float volume, SoundSource source, SoundInstance sound) {
        return calculateVolume(Heard.adjust(sound, volume), source);
    }
}
