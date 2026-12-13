package com.itmecasey.barelyheard.mixin;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelyheard.client.Ring;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class HudMixin {
    // every return, not only the last: Forge draws its own layers and returns early
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void barelyheard$ring(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
        if (!Minecraft.getInstance().options.hideGui) {
            graphics.nextStratum();
            Ring.draw(Canvas.of(graphics), graphics.guiWidth(), graphics.guiHeight());
        }
    }
}
