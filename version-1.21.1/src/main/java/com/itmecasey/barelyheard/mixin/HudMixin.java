package com.itmecasey.barelyheard.mixin;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelyheard.client.Ring;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class HudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void barelyheard$ring(GuiGraphics graphics, DeltaTracker delta, CallbackInfo info) {
        if (!Minecraft.getInstance().options.hideGui) {
            Ring.draw(Canvas.of(graphics), graphics.guiWidth(), graphics.guiHeight());
        }
    }
}
