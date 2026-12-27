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
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The player's sliders, mufflers, and speed-of-sound delay go in where the engine plays and scales sounds. */
@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void barelyheard$delay(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> info) {
        if (Heard.delayIfDistant(sound)) {
            info.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }

    @WrapOperation(method = {"play", "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float barelyheard$volume(SoundEngine engine, float volume, SoundSource source, Operation<Float> original,
            @Local(argsOnly = true) SoundInstance sound) {
        return original.call(engine, Heard.adjust(sound, volume), source);
    }
}
