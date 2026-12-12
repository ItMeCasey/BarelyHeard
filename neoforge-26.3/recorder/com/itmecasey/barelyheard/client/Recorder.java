package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.core.Ambience;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.version.Mc;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.lwjgl.system.MemoryUtil;

/**
 * Dev only (gradle -PshowcaseRecord): flies the camera through the Sound Showcase world, writes the frames to ffmpeg and
 * logs which sounds are playing. The game's own audio goes to a file through OpenAL's wave writer.
 */
@EventBusSubscriber(modid = "barelyheard", value = Dist.CLIENT)
public final class Recorder {
    private static final int FPS = 30;
    private static final double EYES = 64 + 0.05;
    private static final double EYE_HEIGHT = 1.62;
    /** Time at a new spot before filming: the chunks arrive and the last place's sounds fade away. */
    private static final double SETTLE = 4.5;
    private static final double BIOME_SHOT = 10.0;
    private static final double BLOCK_SHOT = 3.0;
    /** The storm ones are last, so the weather turns only once. */
    private static final List<String> SHOWN = List.of("campfire", "furnace", "lava", "portal", "brewing_stand",
            "beacon", "bee_nest", "sculk", "door_rattle", "chain", "rain_glass", "banner");
    private static final List<String> STORM = List.of("door_rattle", "chain", "rain_glass", "banner");

    /** One shot: the camera glides from here to there, panning or looking at something. */
    private record Shot(double x, double z, double toX, double toZ, double seconds, float yaw, float sweep, Vec3 look,
                        String block) {
    }

    private record Frame(byte[] pixels, int repeat) {
    }

    private static final Path OUT = Path.of(System.getProperty("barelyheard.record", "record"));
    private static final List<Shot> SHOTS = new ArrayList<>();
    private static final BlockingQueue<Frame> FRAMES = new ArrayBlockingQueue<>(6);

    private static int stage;
    private static long mark;
    private static long start;
    private static long shotStart;
    private static int shot;
    private static boolean filming;
    private static boolean placed;
    /** Seconds of video filmed before this shot. */
    private static double filmed;
    private static int written;
    private static PrintWriter log;
    private static Process ffmpeg;
    private static Thread writer;
    private static int callsDone;
    private static double lastState = -1;
    private static boolean onceDone;

    private Recorder() {
    }

    private static void route() {
        // the showcase world has plots for the vanilla groups, which end with the End
        int plots = Ambience.PLACES.indexOf("end") + 1;
        for (int i = 0; i < plots; i++) {
            // the plots snake: left to right, then back
            int row = i / 6;
            int way = row % 2 == 0 ? 1 : -1;
            int column = way > 0 ? i % 6 : 5 - i % 6;
            double middle = column * 48 + 24.5;
            double z = row * 48 + 24.5;
            SHOTS.add(new Shot(middle - way * 18, z, middle + way * 14, z, BIOME_SHOT, way > 0 ? -90 : 90, 35, null,
                    ""));
        }
        for (String name : SHOWN) {
            int station = Ambience.BLOCKS.indexOf(name);
            double sx = 8 + station % 6 * 18 + 0.5;
            double sz = 264 + station / 6 * 18 + 0.5;
            boolean roofed = name.startsWith("rain_");
            Vec3 look = roofed ? new Vec3(sx, 65.5, sz + 8) : new Vec3(sx, 64.7, sz);
            SHOTS.add(new Shot(sx - (roofed ? 0 : 1.5), sz - (roofed ? 1.5 : 6), sx, sz - (roofed ? 0 : 3.5),
                    BLOCK_SHOT, 0, 0, look, name));
        }
    }

    private static void command(Minecraft minecraft, String command) {
        var server = minecraft.getSingleplayerServer();
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    private static double since(long nanos) {
        return (System.nanoTime() - nanos) / 1e9;
    }

    private static void pling(Minecraft minecraft) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 2.0F, 1.0F));
    }

    private static void on(String key) {
        if (!Heard.SETTINGS.on(key)) {
            Heard.SETTINGS.toggle(key);
        }
    }

    private static void off(String key) {
        if (Heard.SETTINGS.on(key)) {
            Heard.SETTINGS.toggle(key);
        }
    }

    /** Puts the camera where this shot has it, so many seconds in. */
    private static void stand(Minecraft minecraft, double time) {
        Shot now = SHOTS.get(shot);
        double t = Mth.clamp(time / now.seconds(), 0, 1);
        double x = Mth.lerp(t, now.x(), now.toX());
        double z = Mth.lerp(t, now.z(), now.toZ());
        // glance left, then right, at the scenery
        float yaw = now.yaw() + (float) (now.sweep() * Math.sin(t * Math.PI * 2));
        float pitch = 6;
        if (now.look() != null) {
            double dx = now.look().x - x;
            double dz = now.look().z - z;
            yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            pitch = (float) Math.toDegrees(Math.atan2(EYES + EYE_HEIGHT - now.look().y, Math.hypot(dx, dz)));
        }
        var player = minecraft.player;
        player.snapTo(x, EYES, z, yaw, pitch);
        player.setYHeadRot(yaw);
        player.setDeltaMovement(Vec3.ZERO);
    }

    /** Goes to the next spot; filming starts once it has settled. */
    private static void arrive(Minecraft minecraft) {
        Shot now = SHOTS.get(shot);
        command(minecraft, "weather " + (STORM.contains(now.block()) ? "thunder" : "clear"));
        command(minecraft, String.format(Locale.ROOT, "tp @a %.2f 64 %.2f", now.x(), now.z()));
        shotStart = System.nanoTime();
        filming = false;
        placed = false;
        callsDone = 0;
        onceDone = false;
    }

    @SubscribeEvent
    static void before(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        // half a second after the teleport, so the server has moved us first
        if (stage == 5 && minecraft.player != null && since(shotStart) > 0.5) {
            stand(minecraft, filming ? since(shotStart) : 0);
            placed = true;
        }
    }

    @SubscribeEvent
    static void after(RenderFrameEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        try {
            step(minecraft);
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void step(Minecraft minecraft) throws IOException, InterruptedException {
        if (stage == 0) {
            if (minecraft.player == null || minecraft.level == null || minecraft.getSingleplayerServer() == null
                    || minecraft.gui.screen() != null) {
                return;
            }
            route();
            Files.createDirectories(OUT);
            off(Settings.AMBIENT);
            off(Settings.BLOCK_SOUNDS);
            command(minecraft, "gamemode spectator @a");
            command(minecraft, "tp @a 2 64 24.5 -90 6");
            command(minecraft, "time set noon");
            command(minecraft, "weather clear");
            if (!minecraft.gui.hud.isHidden()) {
                minecraft.gui.hud.toggle();
            }
            mark = System.nanoTime();
            stage = 1;
        } else if (stage == 1 && since(mark) > 12) {
            minecraft.getSoundManager().stop();
            mark = System.nanoTime();
            stage = 2;
        } else if (stage == 2 && since(mark) > 2) {
            pling(minecraft);
            mark = System.nanoTime();
            stage = 3;
        } else if (stage == 3 && since(mark) > 1.5) {
            on(Settings.AMBIENT);
            on(Settings.BLOCK_SOUNDS);
            log = new PrintWriter(Files.newBufferedWriter(OUT.resolve("sounds.log")));
            log.println("0|LEAD|" + since(mark));
            start = System.nanoTime();
            stage = 5;
            arrive(minecraft);
        } else if (stage == 5) {
            double settle = shot > 0 && STORM.contains(SHOTS.get(shot).block())
                    && !STORM.contains(SHOTS.get(shot - 1).block()) ? SETTLE + 3 : SETTLE;
            if (!filming) {
                if (placed && since(shotStart) > settle) {
                    filming = true;
                    // where in the video this shot lands, and where in the audio it was recorded
                    log.println(String.format(Locale.ROOT, "%.3f|SEG|%.3f|%.3f", filmed, since(start),
                            SHOTS.get(shot).seconds()));
                    shotStart = System.nanoTime();
                }
                return;
            }
            double time = since(shotStart);
            if (time >= SHOTS.get(shot).seconds()) {
                filmed += SHOTS.get(shot).seconds();
                if (++shot == SHOTS.size()) {
                    pling(minecraft);
                    log.println(String.format(Locale.ROOT, "%.3f|END|%.3f", filmed, since(start)));
                    mark = System.nanoTime();
                    stage = 6;
                } else {
                    arrive(minecraft);
                }
                return;
            }
            events(minecraft, time);
            capture(minecraft, filmed + time);
        } else if (stage == 6 && since(mark) > 2) {
            stage = 7;
            log.close();
            FRAMES.put(new Frame(null, 0));
            writer.join();
            ffmpeg.waitFor();
            minecraft.stop();
        }
    }

    private static void play(Minecraft minecraft, String name, SoundSource source, double x, double y, double z) {
        minecraft.getSoundManager().play(new SimpleSoundInstance(Mc.sound("barelyheard:" + name), source, 1.0F, 1.0F,
                SoundInstance.createUnseededRandom(), x, y, z));
    }

    /** The calls and one-offs each shot should be heard with, and the running log. */
    private static void events(Minecraft minecraft, double time) {
        String name = SHOTS.get(shot).block();
        Vec3 ears = minecraft.player.getEyePosition();
        String bed = Ambient.BEDS.entrySet().stream().filter(entry -> entry.getValue().target > 0)
                .map(java.util.Map.Entry::getKey).findFirst().orElse("");
        String place = bed.replace("_day", "").replace("_night", "");
        if (name.isEmpty()) {
            List<String> calls = Ambience.calls(place, false);
            if (callsDone < calls.size() && time > 1.5 + callsDone * 3.0) {
                play(minecraft, calls.get(callsDone), SoundSource.AMBIENT, ears.x + (callsDone % 2 == 0 ? 5 : -5),
                        ears.y + 2, ears.z + 4);
                callsDone++;
            }
        } else {
            var emitter = Ambience.block(blockOf(name), true);
            if (emitter != null && !emitter.loop() && !onceDone && time > 0.2) {
                onceDone = true;
                Vec3 look = SHOTS.get(shot).look();
                play(minecraft, "b_" + name, SoundSource.BLOCKS, look.x, look.y, look.z);
            }
        }
        double video = filmed + time;
        if (video - lastState >= 0.25 || time < 0.05) {
            lastState = video;
            TreeSet<String> loops = new TreeSet<>();
            if (!bed.isEmpty()) {
                loops.add(bed);
            }
            Ambient.BLOCKS.values().stream().filter(sound -> sound.target > 0 && !sound.isStopped())
                    .forEach(sound -> loops.add(Mc.soundId(sound).substring("barelyheard:".length())));
            if (minecraft.level.getRainLevel(1.0F) > 0.2F) {
                loops.add("rain");
            }
            log.println(String.format(Locale.ROOT, "%.3f|STATE|%s|%s", video,
                    name.isEmpty() ? "biome:" + place : "block:" + name, String.join(",", loops)));
        }
    }

    /** A block that makes this station's sound, to ask whether it is a loop. */
    private static String blockOf(String sound) {
        return switch (sound) {
            case "door_rattle" -> "oak_door";
            case "trapdoor_rattle" -> "oak_trapdoor";
            case "gate_rattle" -> "oak_fence_gate";
            case "pane_rattle" -> "glass_pane";
            case "sign_squeak" -> "oak_hanging_sign";
            case "banner" -> "white_banner";
            case "leaves" -> "oak_leaves";
            case "cauldron_drip" -> "water_cauldron";
            case "amethyst" -> "amethyst_cluster";
            case "ice_creak" -> "packed_ice";
            default -> sound;
        };
    }

    @SubscribeEvent
    static void heard(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (stage == 5 && filming && sound != null && !(sound instanceof LoopSound)
                && Mc.soundId(sound).startsWith("barelyheard:")) {
            log.println(String.format(Locale.ROOT, "%.3f|CALL|%s", filmed + since(shotStart),
                    Mc.soundId(sound).substring("barelyheard:".length())));
        }
    }

    private static void capture(Minecraft minecraft, double time) throws IOException {
        int due = (int) (time * FPS) + 1 - written;
        if (due <= 0) {
            return;
        }
        written += due;
        var target = minecraft.gameRenderer.mainRenderTarget();
        if (ffmpeg == null) {
            encoder(target.width, target.height);
        }
        Screenshot.takeScreenshot(target, image -> {
            try (image) {
                int size = image.getWidth() * image.getHeight() * 4;
                byte[] pixels = new byte[size];
                MemoryUtil.memByteBuffer(image.getPointer(), size).get(pixels);
                FRAMES.put(new Frame(pixels, due));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private static void encoder(int width, int height) throws IOException {
        ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", width + "x" + height,
                "-r", Integer.toString(FPS), "-i", "-", "-vf", "scale=1920:1080:flags=lanczos", "-c:v", "libx264",
                "-preset", "veryfast", "-crf", "18", "-pix_fmt", "yuv420p", OUT.resolve("frames.mp4").toString())
                .redirectErrorStream(true).redirectOutput(OUT.resolve("ffmpeg.log").toFile()).start();
        OutputStream in = ffmpeg.getOutputStream();
        writer = new Thread(() -> {
            try (in) {
                for (Frame frame = FRAMES.take(); frame.pixels() != null; frame = FRAMES.take()) {
                    for (int i = 0; i < frame.repeat(); i++) {
                        in.write(frame.pixels());
                    }
                }
            } catch (IOException | InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }, "showcase-encoder");
        writer.start();
    }
}
