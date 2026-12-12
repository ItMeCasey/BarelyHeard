package com.itmecasey.barelyheard.mixin;

import com.itmecasey.barelyheard.client.Heard;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The player's sliders and the mufflers go in where the engine works out how loud a sound is. */
@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @WrapOperation(method = {"play", "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float barelyheard$volume(SoundEngine engine, float volume, SoundSource source, Operation<Float> original,
            @Local(argsOnly = true) SoundInstance sound) {
        return original.call(engine, Heard.adjust(sound, volume), source);
    }
}
