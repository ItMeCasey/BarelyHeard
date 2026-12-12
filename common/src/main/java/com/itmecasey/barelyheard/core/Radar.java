package com.itmecasey.barelyheard.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.ArrayDeque;
import java.util.List;

/** The sounds heard lately, and how they are grouped into markers around the crosshair. */
public final class Radar {
    /** Sounds within this angle of each other and of the same kind share a marker; one creature always does. */
    private static final double MERGE_DEGREES = 20;
    private static final int KEPT = 256;

    /** One sound: where and when it played. {@code name} is whatever the caller wants to show for it. */
    public record Heard(SoundKind kind, String id, Object name, double x, double y, double z, long time, int color,
                        boolean always, String faceName, Object face) {
    }

    /** One marker to draw. Bearing is degrees clockwise from straight ahead; height is -1 below, 0 level, 1 above. */
    public record Marker(Heard sound, double bearing, double distance, int height, int count, double age) {
    }

    private final Deque<Heard> heard = new ArrayDeque<>();

    public void add(Heard sound) {
        heard.addLast(sound);
        while (heard.size() > KEPT) {
            heard.removeFirst();
        }
    }

    public void clear() {
        heard.clear();
    }

    /** Degrees from straight ahead to a point, positive to the right, for a player facing {@code yaw}. */
    public static double bearing(double dx, double dz, float yaw) {
        double degrees = Math.toDegrees(Math.atan2(-dx, dz)) - yaw;
        degrees %= 360;
        if (degrees >= 180) {
            degrees -= 360;
        }
        if (degrees < -180) {
            degrees += 360;
        }
        return degrees;
    }

    /**
     * The markers to show: newest sound of each group, pinned ones first and then the nearest, at most {@code max}.
     */
    public List<Marker> markers(long now, int duration, double x, double y, double z, float yaw, int max) {
        heard.removeIf(sound -> now - sound.time() > duration || sound.time() > now);
        List<Marker> all = new ArrayList<>();
        var newestFirst = heard.descendingIterator();
        while (newestFirst.hasNext()) {
            Heard sound = newestFirst.next();
            double dx = sound.x() - x;
            double dy = sound.y() - y;
            double dz = sound.z() - z;
            double bearing = bearing(dx, dz, yaw);
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            int height = dy > 2 ? 1 : dy < -2 ? -1 : 0;
            boolean merged = false;
            for (int i = 0; i < all.size() && !merged; i++) {
                Marker marker = all.get(i);
                double apart = Math.abs(marker.bearing() - bearing);
                // one creature has one marker, however far it has moved since its older sounds
                boolean same = sound.face() != null && marker.sound().face() == sound.face();
                if (same) {
                    merged = true;
                } else if (marker.sound().kind() == sound.kind()
                        && marker.sound().faceName().equals(sound.faceName()) && marker.height() == height
                        && SoundIcons.of(marker.sound().id(), sound.kind()).equals(SoundIcons.of(sound.id(), sound.kind()))
                        && Math.min(apart, 360 - apart) <= MERGE_DEGREES) {
                    all.set(i, new Marker(marker.sound(), marker.bearing(), Math.min(marker.distance(), distance),
                            height, marker.count() + 1, marker.age()));
                    merged = true;
                }
            }
            if (!merged) {
                all.add(new Marker(sound, bearing, distance, height, 1, (now - sound.time()) / (double) duration));
            }
        }
        all.sort(Comparator.<Marker, Boolean>comparing(marker -> !marker.sound().always())
                .thenComparingDouble(Marker::distance));
        return all.size() > max ? new ArrayList<>(all.subList(0, max)) : all;
    }
}
