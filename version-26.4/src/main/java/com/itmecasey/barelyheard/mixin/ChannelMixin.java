package com.itmecasey.barelyheard.mixin;

import com.itmecasey.barelyheard.client.Echo;
import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A sound gets the effects of the place as it starts. */
@Mixin(Channel.class)
abstract class ChannelMixin {
    @Shadow
    @Final
    private int source;

    @Inject(method = "play", at = @At("HEAD"))
    private void barelyheard$effects(CallbackInfo info) {
        Echo.apply(source);
    }
}
