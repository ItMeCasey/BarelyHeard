package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.core.Radar;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.SoundKind;
import com.itmecasey.barelyheard.version.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** The markers around the crosshair. */
public final class Ring {
    private Ring() {
    }

    public static Glyph glyph(SoundKind kind) {
        return new Glyph(Content.ID, kind.key());
    }

    public static void draw(Canvas canvas, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        Settings settings = Heard.SETTINGS;
        if (minecraft.player == null || !settings.on(Settings.ENABLED)) {
            return;
        }
        var at = minecraft.player.position();
        var markers = Heard.RADAR.markers(Heard.ticks(), settings.number(Settings.DURATION), at.x, at.y, at.z,
                minecraft.player.getYRot(), settings.number(Settings.MARKERS));
        int centerX = screenWidth / 2 + settings.number(Settings.OFFSET_X);
        int centerY = screenHeight / 2 + settings.number(Settings.OFFSET_Y);
        int radius = settings.number(Settings.RADIUS);
        float scale = settings.number(Settings.SCALE) / 100.0F;
        for (Radar.Marker marker : markers) {
            double fade = marker.age() < 0.6 ? 1 : Math.max(0, (1 - marker.age()) / 0.4);
            double near = settings.on(Settings.SHOW_DISTANCE)
                    ? 1 - 0.5 * Math.min(1, marker.distance() / 48.0) : 1;
            int alpha = (int) (255 * settings.number(Settings.OPACITY) / 100.0 * fade * (0.4 + 0.6 * near));
            if (alpha < 8) {
                continue;
            }
            int color = alpha << 24 | marker.sound().color() & 0xFFFFFF;
            double angle = Math.toRadians(marker.bearing());
            for (int step = -5; step <= 5; step++) {
                double arc = angle + Math.toRadians(step * 2);
                int x = centerX + (int) Math.round(Math.sin(arc) * radius);
                int y = centerY - (int) Math.round(Math.cos(arc) * radius);
                canvas.fill(x - 1, y - 1, x + 1, y + 1, color);
            }
            float size = (float) (scale * (0.7 + 0.3 * near));
            double out = radius + 4 + Glyph.SIZE * size / 2;
            int x = centerX + (int) Math.round(Math.sin(angle) * out);
            int y = centerY - (int) Math.round(Math.cos(angle) * out);
            int half = Math.round(Glyph.SIZE * size / 2);
            if (settings.on(Settings.SHOW_ICON)) {
                Mc.scaled(canvas, x, y, size, () -> canvas.glyph(glyph(marker.sound().kind()), -Glyph.SIZE / 2,
                        -Glyph.SIZE / 2, color));
            }
            if (settings.on(Settings.SHOW_HEIGHT) && marker.height() != 0) {
                // a small triangle pointing up or down, right of the icon
                for (int row = 0; row < 3; row++) {
                    int width = marker.height() > 0 ? row : 2 - row;
                    canvas.fill(x + half + 4 - width, y - 1 + row, x + half + 5 + width, y + row, color);
                }
            }
            String text = "";
            if (marker.count() > 1) {
                text = "x" + marker.count();
            }
            if (settings.on(Settings.SHOW_METERS)) {
                text += (text.isEmpty() ? "" : " ") + Math.round(marker.distance()) + "m";
            }
            int textY = y + half + 1;
            if (!text.isEmpty()) {
                Component line = Component.literal(text);
                canvas.shadowText(line, x - canvas.textWidth(line) / 2, textY, color);
                textY += 9;
            }
            if (settings.on(Settings.SHOW_NAME) && marker.sound().name() instanceof Component name) {
                canvas.shadowText(name, x - canvas.textWidth(name) / 2, textY, color);
            }
        }
    }
}
