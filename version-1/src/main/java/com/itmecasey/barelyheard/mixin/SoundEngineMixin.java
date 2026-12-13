package com.itmecasey.barelyheard.mixin;

import com.itmecasey.barelyheard.client.Heard;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The player's sliders and the mufflers go in where the engine works out how loud a sound is. */
@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Shadow
    private float calculateVolume(float volume, SoundSource source) {
        throw new AssertionError();
    }

    @Redirect(method = {"play", "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float barelyheard$volume(SoundEngine engine, float volume, SoundSource source, SoundInstance sound) {
        return calculateVolume(Heard.adjust(sound, volume), source);
    }
}
