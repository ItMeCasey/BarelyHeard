package com.itmecasey.barelyheard.version;

import com.itmecasey.barelyheard.client.Heard;
import com.itmecasey.barelyheard.core.Settings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Drag the ring to where it should be. */
final class PlaceScreen extends Screen {
    private final Screen parent;

    PlaceScreen(Screen parent) {
        super(Component.translatable("gui.barelyheard.place"));
        this.parent = parent;
    }

    private void moveTo(double x, double y) {
        Heard.SETTINGS.set(Settings.OFFSET_X, (int) x - width / 2);
        Heard.SETTINGS.set(Settings.OFFSET_Y, (int) y - height / 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int x = width / 2 + Heard.SETTINGS.number(Settings.OFFSET_X);
        int y = height / 2 + Heard.SETTINGS.number(Settings.OFFSET_Y);
        int radius = Heard.SETTINGS.number(Settings.RADIUS);
        for (int degrees = 0; degrees < 360; degrees += 4) {
            int dotX = x + (int) Math.round(Math.sin(Math.toRadians(degrees)) * radius);
            int dotY = y - (int) Math.round(Math.cos(Math.toRadians(degrees)) * radius);
            graphics.fill(dotX - 1, dotY - 1, dotX + 1, dotY + 1, 0xFF2EC4D6);
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        moveTo(x, y);
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        moveTo(x, y);
        return true;
    }

    @Override
    public void onClose() {
        Mc.open(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
