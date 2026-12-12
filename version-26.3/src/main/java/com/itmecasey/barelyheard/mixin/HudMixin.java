package com.itmecasey.barelyheard.mixin;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelyheard.client.Ring;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class HudMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void barelyheard$ring(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
        if (!((Hud) (Object) this).isHidden()) {
            graphics.nextStratum();
            Ring.draw(Canvas.of(graphics), graphics.guiWidth(), graphics.guiHeight());
        }
    }
}
