package com.itmecasey.barelyheard.forge;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.client.Ring;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The visualizer on Forge 1.20.1, whose HUD class replaces the method HudMixin hooks, so that hook never runs here.
 */
@Mod.EventBusSubscriber(modid = Content.ID, value = Dist.CLIENT)
public final class ForgeHud {
    private ForgeHud() {
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        if (!Minecraft.getInstance().options.hideGui) {
            Ring.draw(Canvas.of(event.getGuiGraphics()), event.getGuiGraphics().guiWidth(),
                    event.getGuiGraphics().guiHeight());
        }
    }
}
