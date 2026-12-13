package com.itmecasey.barelyheard.version;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelyheard.mixin.ChannelAccessor;
import com.itmecasey.barelyheard.mixin.SoundEngineAccessor;
import com.itmecasey.barelyheard.mixin.SoundManagerAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.BiConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** The client calls whose names differ between Minecraft versions. */
public final class Mc {
    private static final String KEYS = "key.category.barelyheard.keys";

    public interface OnSound {
        void play(SoundInstance sound, WeighedSoundEvents event, float range);
    }

    private Mc() {
    }

    public static KeyMapping key(String name) {
        return new KeyMapping(name, InputConstants.UNKNOWN.getValue(), KEYS);
    }

    public static KeyMapping key(String name, int code) {
        return new KeyMapping(name, code, KEYS);
    }

    public static SoundEventListener listener(OnSound onSound) {
        return Listeners.of(onSound);
    }

    public static String soundId(SoundInstance sound) {
        return sound.getLocation().toString();
    }

    public static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.tryParse(id));
    }

    public static boolean isNight(Level level) {
        return level.isNight() && level.getThunderLevel(1.0F) < 0.2F;
    }

    public static float volume(SoundInstance sound) {
        return sound.getVolume();
    }

    public static List<String> allSounds() {
        return Minecraft.getInstance().getSoundManager().getAvailableSounds().stream().map(ResourceLocation::toString)
                .sorted().toList();
    }

    /** Hands the current loudness to everything already playing. */
    public static void refreshVolumes() {
        Minecraft minecraft = Minecraft.getInstance();
        for (SoundSource source : SoundSource.values()) {
            minecraft.getSoundManager().updateSourceVolume(source, minecraft.options.getSoundSourceVolume(source));
        }
    }

    /** Runs on the sound thread: first the one job, then the other for every sound source that is playing. */
    public static void onSoundThread(Runnable first, IntConsumer source) {
        var engine = ((SoundManagerAccessor) Minecraft.getInstance().getSoundManager()).barelyheard$engine();
        ((SoundEngineAccessor) engine).barelyheard$channels().executeOnChannels(channels -> {
            first.run();
            channels.forEach(channel -> source.accept(((ChannelAccessor) channel).barelyheard$source()));
        });
    }

    public static String dimension(Level level) {
        return level.dimension().location().toString();
    }

    public static String biome(Level level, BlockPos pos) {
        return level.getBiome(pos).unwrapKey().map(key -> key.location().toString()).orElse("");
    }

    public static void open(Screen screen) {
        Screens.open(screen);
    }

    public static void openPlacement(Screen parent) {
        open(new PlaceScreen(parent));
    }

    public static void overlay(Component message) {
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.displayClientMessage(message, true);
        }
    }

    /** Draws with the origin at a point, turned clockwise and scaled. */
    public static void turned(Canvas canvas, int x, int y, float radians, float scale, Runnable draw) {
        var pose = canvas.raw().pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(Axis.ZP.rotation(radians));
        pose.scale(scale, scale, 1);
        draw.run();
        pose.popPose();
    }

    public static void dot(Level level, double x, double y, double z) {
        Vector3f color = new Vector3f(0x2E / 255.0F, 0xC4 / 255.0F, 0xD6 / 255.0F);
        level.addParticle(new DustParticleOptions(color, 1.0F), true, x, y, z, 0, 0, 0);
    }
}
