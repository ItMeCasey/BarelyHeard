package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelyheard.Content;
import com.itmecasey.barelyheard.core.Radar;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.SoundIcons;
import com.itmecasey.barelyheard.version.Faces;
import com.itmecasey.barelyheard.version.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** The markers around the crosshair. */
public final class Ring {
    private Ring() {
    }

    /** A whole smooth texture of the mod's, stretched over a box and tinted. */
    private static void picture(Canvas canvas, String name, int x, int y, int width, int height, int tint) {
        canvas.texture(Content.ID, "textures/gui/" + name + ".png", x, y, 0, 0, width, height, width, height, tint);
    }

    public static void draw(Canvas canvas, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        Settings settings = Heard.SETTINGS;
        if (ClientTest.ON) {
            ClientTest.draw(canvas);
        }
        if (minecraft.player == null || !settings.on(Settings.ENABLED)) {
            return;
        }
        var at = minecraft.player.position();
        var markers = Heard.RADAR.markers(Heard.ticks(), settings.number(Settings.DURATION), at.x, at.y, at.z,
                minecraft.player.getYRot(), settings.number(Settings.MARKERS));
        int centerX = screenWidth / 2 + settings.number(Settings.OFFSET_X);
        int centerY = screenHeight / 2 + settings.number(Settings.OFFSET_Y);
        int radius = settings.number(Settings.RADIUS);
        int thickness = settings.number(Settings.THICKNESS);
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
            Mc.turned(canvas, centerX, centerY, (float) angle, radius / 60.0F,
                    () -> picture(canvas, "arc/" + thickness, -16, -66, 32, 16, color));
            float size = (float) (scale * (0.75 + 0.25 * near));
            int box = Math.round(18 * size);
            int half = box / 2;
            double out = radius + 4 + thickness / 2.0 + half;
            int x = centerX + (int) Math.round(Math.sin(angle) * out);
            int y = centerY - (int) Math.round(Math.cos(angle) * out);
            boolean head = settings.on(Settings.SHOW_HEADS) && marker.sound().face() != null;
            if (head || settings.on(Settings.SHOW_ICON)) {
                picture(canvas, "disc", x - half, y - half, box, box, alpha << 24 | 0x101420);
                picture(canvas, "rim", x - half, y - half, box, box, color);
                if (head) {
                    Faces.draw(canvas, marker.sound().face(), x - half + 2, y - half + 2, box - 4);
                } else {
                    int icon = Math.round(box * 0.6F);
                    picture(canvas, "icon/" + SoundIcons.of(marker.sound().id(), marker.sound().kind()), x - icon / 2, y - icon / 2, icon, icon,
                            color);
                }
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
