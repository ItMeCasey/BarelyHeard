package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.core.Muffling;
import com.itmecasey.barelyheard.core.Radar;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.SoundKind;
import com.itmecasey.barelyheard.core.Volumes;
import com.itmecasey.barelyheard.script.ScriptEvents;
import com.itmecasey.barelyheard.script.Scripts;
import com.itmecasey.barelyheard.script.SoundEvent;
import com.itmecasey.barelyheard.version.Faces;
import com.itmecasey.barelyheard.version.Mc;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/** Everything the client knows about what it hears. */
public final class Heard {
    private static final int HISTORY = 60;
    private static final int MAX_TRACKED_OCC = 128;
    private static final long OCC_TTL_TICKS = 100L;
    /** Keeps a silenced loop playing, so it comes back when it is no longer silenced. */
    private static final float ALMOST_SILENT = 0.0001F;

    private record TrackedPos(double x, double y, double z, long lastTick) {
    }

    private record DelayedSound(net.minecraft.client.resources.sounds.SoundInstance sound, long playAt) {
    }

    private static final Map<Long, TrackedPos> TRACKED_OCC = new LinkedHashMap<>();
    private static final List<DelayedSound> DELAYED = new ArrayList<>();
    private static boolean playingDelayed;

    public static final Settings SETTINGS = Scripts.SETTINGS;
    public static final Radar RADAR = new Radar();
    /** The mufflers whose range this player is looking at. */
    public static final Set<BlockPos> OUTLINES = new LinkedHashSet<>();

    public static KeyMapping openKey;
    public static KeyMapping muteKey;
    public static KeyMapping toggleKey;

    private static final Map<String, Component> HISTORY_NAMES = new LinkedHashMap<>();
    private static long ticks;
    private static int muffled = Volumes.NORMAL;
    private static int seenRevision;
    private static boolean listening;

    static {
        Scripts.recent(Heard::recent);
    }

    private Heard() {
    }

    public static long ticks() {
        return ticks;
    }

    /** The sounds heard lately, newest first. */
    public static List<String> recent() {
        List<String> ids = new ArrayList<>(HISTORY_NAMES.keySet());
        Collections.reverse(ids);
        return ids;
    }

    /** What a sound should be multiplied by: the player's slider, then the quietest muffler around the player. */
    public static float gain(SoundInstance sound) {
        String id = Mc.soundId(sound);
        if (Ambient.replaces(id)) {
            return 0;
        }
        float gain = Volumes.percent(SETTINGS, id) / 100.0F;
        if (!isInterface(sound)) {
            gain *= muffled / 100.0F;
        }
        return gain;
    }

    /** The loudness to hand the sound engine in place of the sound's own. */
    /** How often the sound engine has asked for a volume; the client test fails if the hook never runs. */
    static int adjusted;

    public static float adjust(SoundInstance sound, float volume) {
        adjusted++;
        float gain = gain(sound);
        if (gain == 0 && sound.isLooping()) {
            return ALMOST_SILENT;
        }
        return volume * gain;
    }

    private static boolean isInterface(SoundInstance sound) {
        // the biome beds are heard everywhere like a menu click, but mufflers and history treat them as sounds
        return sound.isRelative() && sound.getAttenuation() == SoundInstance.Attenuation.NONE
                && sound.getSource() != SoundSource.MUSIC && !Mc.soundId(sound).startsWith("barelyheard:");
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ticks++;
        if (!listening) {
            minecraft.getSoundManager().addListener(Mc.listener(Heard::onPlay));
            listening = true;
        }
        if (minecraft.player == null) {
            Mufflers.LOADED.clear();
            OUTLINES.clear();
            RADAR.clear();
            TRACKED_OCC.clear();
            DELAYED.clear();
        } else if (minecraft.level != null) {
            flushDelayed(minecraft);
            if (ticks % 4 == 0 && SETTINGS.on(Settings.EFFECTS) && SETTINGS.on(Settings.OCCLUSION)) {
                refreshOcclusion(minecraft);
            }
        }
        int now = around(minecraft);
        if (now != muffled || SETTINGS.revision() != seenRevision) {
            muffled = now;
            seenRevision = SETTINGS.revision();
            Mc.refreshVolumes();
        }
        keys(minecraft);
        Place.tick(minecraft, ticks);
        Ambient.tick(minecraft, ticks);
        if (ClientTest.ON) {
            ClientTest.tick(minecraft);
        }
        if (minecraft.level != null && ticks % 8 == 0) {
            Outlines.draw(minecraft);
        }
    }

    private static int around(Minecraft minecraft) {
        Mufflers.LOADED.removeIf(muffler -> muffler.isRemoved() || muffler.getLevel() != minecraft.level);
        if (minecraft.player == null) {
            return Volumes.NORMAL;
        }
        var ears = minecraft.player.getEyePosition();
        int lowest = Volumes.NORMAL;
        for (MufflerBlockEntity muffler : Mufflers.LOADED) {
            var center = net.minecraft.world.phys.Vec3.atCenterOf(muffler.getBlockPos());
            if (muffler.enabled() && Muffling.reaches(muffler.tier(), ears.x - center.x, ears.y - center.y,
                    ears.z - center.z)) {
                lowest = Math.min(lowest, muffler.percent());
            }
        }
        return lowest;
    }

    private static void keys(Minecraft minecraft) {
        while (openKey != null && openKey.consumeClick()) {
            Mc.open(new SoundsScreen());
        }
        while (toggleKey != null && toggleKey.consumeClick()) {
            SETTINGS.toggle(Settings.ENABLED);
        }
        while (muteKey != null && muteKey.consumeClick()) {
            List<String> recent = recent();
            if (!recent.isEmpty() && minecraft.player != null) {
                String id = recent.get(0);
                Volumes.set(SETTINGS, Volumes.Scope.SOUND, id, 0);
                Mc.overlay(Component.translatable("gui.barelyheard.muted", name(id)));
            }
        }
    }

    public static Component name(String id) {
        Component name = HISTORY_NAMES.get(id);
        return name != null ? name : Component.literal(id);
    }

    private static void onPlay(SoundInstance sound, WeighedSoundEvents event, float range) {
        Minecraft minecraft = Minecraft.getInstance();
        String id = Mc.soundId(sound);
        Component subtitle = event.getSubtitle();
        if (!isInterface(sound)) {
            HISTORY_NAMES.remove(id);
            HISTORY_NAMES.put(id, subtitle != null ? subtitle : Component.literal(id));
            if (HISTORY_NAMES.size() > HISTORY) {
                HISTORY_NAMES.remove(HISTORY_NAMES.keySet().iterator().next());
            }
            if (ScriptEvents.listening(ScriptEvents.SOUND_HEARD)) {
                ScriptEvents.fire(ScriptEvents.SOUND_HEARD, new SoundEvent(id, sound.getSource().getName(),
                        sound.getX(), sound.getY(), sound.getZ()));
            }
        }
        // ambience is not something to point at
        if (minecraft.player == null || sound.isRelative() || id.startsWith("barelyheard:")
                || sound.getAttenuation() == SoundInstance.Attenuation.NONE || sound.getSource() == SoundSource.MUSIC) {
            return;
        }
        var feet = minecraft.player.position();
        double distance = feet.distanceTo(new net.minecraft.world.phys.Vec3(sound.getX(), sound.getY(), sound.getZ()));
        if (minecraft.level != null && SETTINGS.on(Settings.EFFECTS)) {
            if (SETTINGS.on(Settings.OCCLUSION) && distance > 0.5 && distance <= 96.0) {
                long k = (((long) (int) Math.floor(sound.getX()) & 0x3FFFFFFL) << 38)
                        | (((long) (int) Math.floor(sound.getZ()) & 0x3FFFFFFL) << 12)
                        | ((long) (int) Math.floor(sound.getY()) & 0xFFFL);
                if (TRACKED_OCC.size() >= MAX_TRACKED_OCC) {
                    TRACKED_OCC.remove(TRACKED_OCC.keySet().iterator().next());
                }
                TRACKED_OCC.put(k, new TrackedPos(sound.getX(), sound.getY(), sound.getZ(), ticks));
                Echo.recordOcclusion(sound.getX(), sound.getY(), sound.getZ(),
                        sampleOcclusion(minecraft, sound.getX(), sound.getY(), sound.getZ()));
            }
            Mc.onSoundThread(() -> {}, Echo::apply);
        }
        if (!SETTINGS.on(Settings.ENABLED)) {
            return;
        }
        if (distance > SETTINGS.number(Settings.MAX_RANGE) || range > 0 && distance > range + 2) {
            return;
        }
        if (!SETTINGS.on(Settings.SHOW_OWN) && sound.getSource() == SoundSource.PLAYERS && distance < 2) {
            return;
        }
        Styles.Style style = Styles.sound(SETTINGS, id);
        if (style.never()) {
            return;
        }
        SoundKind kind = SoundKind.of(id, sound.getSource().getName());
        Styles.Style byKind = Styles.kind(SETTINGS, kind);
        if (!style.always()) {
            if (byKind.never() || Mc.volume(sound) * 100 < SETTINGS.number(Settings.MIN_VOLUME)
                    || !SETTINGS.on(Settings.SHOW_SILENCED) && gain(sound) == 0) {
                return;
            }
        }
        Object face = SETTINGS.on(Settings.SHOW_HEADS)
                ? Faces.find(id, sound.getSource(), sound.getX(), sound.getY(), sound.getZ()) : null;
        int color = style.color() != 0 ? style.color() : byKind.color() != 0 ? byKind.color() : kind.color;
        RADAR.add(new Radar.Heard(kind, id, subtitle != null ? subtitle : Component.literal(id), sound.getX(),
                sound.getY(), sound.getZ(), ticks, color, style.always(), Faces.name(face), face));
    }

    /** Schedules a distant one-shot positional sound for speed-of-sound playback; returns true if delayed. */
    public static boolean delayIfDistant(SoundInstance sound) {
        if (playingDelayed || sound.isRelative() || sound.isLooping()
                || sound.getAttenuation() == SoundInstance.Attenuation.NONE
                || sound.getSource() == SoundSource.MUSIC || "ui".equals(sound.getSource().getName())
                || !SETTINGS.on(Settings.EFFECTS) || !SETTINGS.on(Settings.SPEED_OF_SOUND)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return false;
        }
        double dist = mc.player.getEyePosition().distanceTo(new net.minecraft.world.phys.Vec3(sound.getX(), sound.getY(), sound.getZ()));
        int wait = com.itmecasey.barelyheard.core.SpatialAudio.delayTicks(dist, SETTINGS.number(Settings.SPEED_OF_SOUND_SCALE) / 100.0F);
        if (wait <= 0 || DELAYED.size() >= 48) {
            return false;
        }
        DELAYED.add(new DelayedSound(sound, ticks + wait));
        return true;
    }

    private static void flushDelayed(Minecraft minecraft) {
        if (DELAYED.isEmpty()) {
            return;
        }
        var it = DELAYED.iterator();
        while (it.hasNext()) {
            DelayedSound ds = it.next();
            if (ticks >= ds.playAt()) {
                it.remove();
                playingDelayed = true;
                try {
                    minecraft.getSoundManager().play(ds.sound());
                } finally {
                    playingDelayed = false;
                }
            }
        }
    }

    private static void refreshOcclusion(Minecraft minecraft) {
        if (TRACKED_OCC.isEmpty()) {
            return;
        }
        var it = TRACKED_OCC.entrySet().iterator();
        while (it.hasNext()) {
            TrackedPos tp = it.next().getValue();
            if (ticks - tp.lastTick() > OCC_TTL_TICKS) {
                it.remove();
            } else {
                Echo.recordOcclusion(tp.x(), tp.y(), tp.z(), sampleOcclusion(minecraft, tp.x(), tp.y(), tp.z()));
            }
        }
    }

    /** Fast bounded raymarch with ±0.9m doorway/window diffraction flanking rays [0..1]. */
    private static float sampleOcclusion(Minecraft minecraft, double sx, double sy, double sz) {
        var ears = minecraft.player.getEyePosition();
        double center = rayOcclusion(minecraft, sx, sy, sz, ears.x, ears.y, ears.z);
        if (center <= 0.05) {
            return 0.0F;
        }
        // Horizontal perpendicular unit vector for flanking doorway/window probes
        double dx = ears.x - sx;
        double dz = ears.z - sz;
        double horiz = Math.hypot(dx, dz);
        if (horiz < 2.0) {
            return (float) center;
        }
        double px = -dz / horiz * 0.9;
        double pz = dx / horiz * 0.9;
        double left = rayOcclusion(minecraft, sx + px, sy, sz + pz, ears.x, ears.y, ears.z);
        double right = rayOcclusion(minecraft, sx - px, sy, sz - pz, ears.x, ears.y, ears.z);
        return (float) com.itmecasey.barelyheard.core.SpatialAudio.diffract(center, left, right);
    }

    private static double rayOcclusion(Minecraft minecraft, double sx, double sy, double sz, double ex, double ey, double ez) {
        int bx = (int) Math.floor(sx);
        int by = (int) Math.floor(sy);
        int bz = (int) Math.floor(sz);
        int endX = (int) Math.floor(ex);
        int endY = (int) Math.floor(ey);
        int endZ = (int) Math.floor(ez);
        int startX = bx;
        int startY = by;
        int startZ = bz;

        double dx = ex - sx;
        double dy = ey - sy;
        double dz = ez - sz;

        int stepX = dx > 0 ? 1 : (dx < 0 ? -1 : 0);
        int stepY = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        int stepZ = dz > 0 ? 1 : (dz < 0 ? -1 : 0);

        double tDeltaX = stepX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
        double tDeltaY = stepY == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
        double tDeltaZ = stepZ == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);

        double tMaxX = stepX > 0 ? (bx + 1.0 - sx) * tDeltaX : (stepX < 0 ? (sx - bx) * tDeltaX : Double.POSITIVE_INFINITY);
        double tMaxY = stepY > 0 ? (by + 1.0 - sy) * tDeltaY : (stepY < 0 ? (sy - by) * tDeltaY : Double.POSITIVE_INFINITY);
        double tMaxZ = stepZ > 0 ? (bz + 1.0 - sz) * tDeltaZ : (stepZ < 0 ? (sz - bz) * tDeltaZ : Double.POSITIVE_INFINITY);

        double occ = 0.0;
        // 3D DDA traversal visits every single voxel along the ray so 1-block walls/floors are never skipped.
        for (int i = 0; i < 96 && occ < 1.0; i++) {
            if (bx == endX && by == endY && bz == endZ) {
                break;
            }
            if (!(bx == startX && by == startY && bz == startZ)) {
                var state = minecraft.level.getBlockState(new BlockPos(bx, by, bz));
                if (!state.isAir()) {
                    boolean soft = state.is(net.minecraft.tags.BlockTags.LEAVES)
                            || state.is(net.minecraft.tags.BlockTags.WOOL);
                    boolean glass = state.getBlock() instanceof net.minecraft.world.level.block.TransparentBlock
                            || state.is(net.minecraft.tags.BlockTags.IMPERMEABLE);
                    boolean closedDoor = state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                            && !state.getValue(net.minecraft.world.level.block.DoorBlock.OPEN);
                    boolean closedTrapdoor = state.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock
                            && !state.getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN);
                    if (soft || glass || closedDoor || closedTrapdoor || state.canOcclude()) {
                        occ = com.itmecasey.barelyheard.core.SpatialAudio.occlusionStep(occ, soft, glass);
                    }
                }
            }
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    bx += stepX;
                    tMaxX += tDeltaX;
                } else {
                    bz += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    by += stepY;
                    tMaxY += tDeltaY;
                } else {
                    bz += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }
        }
        return occ;
    }
}
