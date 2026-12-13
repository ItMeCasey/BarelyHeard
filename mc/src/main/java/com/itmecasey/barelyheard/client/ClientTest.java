package com.itmecasey.barelyheard.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelyheard.block.MufflerMenu;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.version.Faces;
import com.itmecasey.barelyheard.version.Mc;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The in-world client test ({@code -Dbarelyheard.clienttest=true}, run by scripts/clienttest.sh): draws a head for every
 * kind of creature in the game, plays every sound past the visualizer, opens every screen and a muffler, then closes the
 * game. A server never draws anything, so SelfTest cannot find a crash here.
 */
public final class ClientTest {
    public static final boolean ON = Boolean.getBoolean("barelyheard.clienttest");

    private static final List<String> FAILURES = new ArrayList<>();
    /** Ids that name each kind of creature, waiting to have its head drawn. */
    private static final List<String> CREATURES = new ArrayList<>();
    private static final List<Runnable> SCREENS = new ArrayList<>();
    private static int ticks;
    private static int creature;
    private static int heads;
    private static List<String> sounds;
    private static int sound;
    private static int screen;
    private static int wait;
    private static int muffler;
    private static BlockPos block;

    private ClientTest() {
    }

    private static void command(Minecraft minecraft, String command) {
        var server = minecraft.getSingleplayerServer();
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    private static void on(String key) {
        if (!Heard.SETTINGS.on(key)) {
            Heard.SETTINGS.toggle(key);
        }
    }

    private static void open(Screen next, int tab) {
        if (tab >= 0) {
            try {
                var field = next.getClass().getDeclaredField("tab");
                field.setAccessible(true);
                field.setInt(next, tab);
            } catch (ReflectiveOperationException e) {
                FAILURES.add("tab " + tab + " of " + next.getClass().getSimpleName() + ": " + e);
            }
        }
        Mc.open(next);
    }

    private static void screens() {
        for (int i = 0; i < 4; i++) {
            int tab = i;
            SCREENS.add(() -> open(new SoundsScreen(), tab));
        }
        for (int i = 0; i < 3; i++) {
            int tab = i;
            SCREENS.add(() -> open(new VisualizerScreen(null), tab));
        }
        SCREENS.add(() -> Mc.open(new EffectsScreen(null)));
        SCREENS.add(() -> Mc.open(new AmbienceScreen(null)));
        SCREENS.add(() -> Mc.openPlacement(new VisualizerScreen(null)));
    }

    /** Called from the HUD: the heads of eight more kinds of creature each frame. */
    static void draw(Canvas canvas) {
        if (ticks < 100) {
            return;
        }
        for (int i = 0; i < 8 && creature < CREATURES.size(); i++, creature++) {
            String id = CREATURES.get(creature);
            // far from anything, so the head comes from a stand-in: the case where the creature is not there
            Object face = Faces.find(id, SoundSource.HOSTILE, 1.0E6, 0, 1.0E6);
            if (face != null) {
                Faces.draw(canvas, face, 4 + i * 20, 4, 16);
                heads++;
            }
        }
    }

    static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        if (ticks == 40) {
            command(minecraft, "gamemode creative @a");
            // on peaceful no monster can be made, so none of their heads would be drawn
            command(minecraft, "difficulty normal");
        } else if (ticks == 80) {
            on(Settings.ENABLED);
            on(Settings.SHOW_HEADS);
            BuiltInRegistries.ENTITY_TYPE.forEach(type -> {
                String[] name = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().split(":");
                CREATURES.add(name[0] + ":entity." + name[1] + ".ambient");
            });
            sounds = Mc.allSounds();
            screens();
        }
        if (ticks <= 100 || creature < CREATURES.size()) {
            if (ticks > 2400) {
                FAILURES.add("the HUD never drew, at creature " + creature);
                done(minecraft);
            }
            return;
        }
        if (sound < sounds.size()) {
            Vec3 at = minecraft.player.position();
            for (int i = 0; i < 10 && sound < sounds.size(); i++, sound++) {
                double angle = sound * 0.7;
                minecraft.getSoundManager().play(new SimpleSoundInstance(Mc.sound(sounds.get(sound)),
                        sound % 2 == 0 ? SoundSource.HOSTILE : SoundSource.BLOCKS, 1.0F, 1.0F,
                        SoundInstance.createUnseededRandom(), at.x + 6 * Math.sin(angle), at.y + 1,
                        at.z + 6 * Math.cos(angle)));
            }
        } else if (--wait > 0) {
            return;
        } else if (screen < SCREENS.size()) {
            SCREENS.get(screen++).run();
            wait = 20;
        } else {
            muffler(minecraft);
        }
    }

    private static void muffler(Minecraft minecraft) {
        wait = 30;
        switch (muffler++) {
            case 0 -> {
                Mc.open(null);
                block = minecraft.player.blockPosition().east(2).above();
                command(minecraft, "setblock " + block.getX() + " " + block.getY() + " " + block.getZ()
                        + " barelyheard:muffler_3");
            }
            case 1 -> minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(block), Direction.WEST, block, false));
            case 2 -> {
                if (!(minecraft.player.containerMenu instanceof MufflerMenu)) {
                    FAILURES.add("the muffler did not open");
                }
                minecraft.player.closeContainer();
                command(minecraft, "setblock " + block.getX() + " " + block.getY() + " " + block.getZ() + " air");
            }
            default -> done(minecraft);
        }
    }

    private static void done(Minecraft minecraft) {
        if (Heard.adjusted == 0) {
            FAILURES.add("the sound engine never asked for a volume: the sliders and mufflers do nothing");
        }
        Faces.BROKEN.forEach(name -> FAILURES.add("head of " + name));
        FAILURES.forEach(failure -> System.out.println("CLIENTTEST FAIL " + failure));
        System.out.println("CLIENTTEST drew " + heads + " heads, played " + sound + " sounds, opened " + screen
                + " screens");
        System.out.println("CLIENTTEST DONE failures=" + FAILURES.size());
        ticks = Integer.MIN_VALUE;
        minecraft.stop();
    }
}
