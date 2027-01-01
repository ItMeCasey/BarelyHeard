package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.SpatialAudio;
import com.itmecasey.barelyheard.core.Surroundings;
import com.itmecasey.barelyheard.version.Mc;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Looks around the listener now and then, and eases the effects toward how that kind of place sounds. */
public final class Place {
    private static final double REACH = 32;
    private static final Vec3[] RAYS = rays();

    private static Surroundings here = Surroundings.OPEN;
    private static float[] values = Echo.plain();
    private static float[] sent = Echo.plain();
    private static boolean wasActive;

    private Place() {
    }

    public static Surroundings here() {
        return here;
    }

    /** Evenly spread directions, none of them straight down, so the floor does not count as a wall. */
    private static Vec3[] rays() {
        Vec3[] rays = new Vec3[24];
        for (int i = 0; i < rays.length; i++) {
            double y = -0.25 + 1.25 * (i + 0.5) / rays.length;
            double flat = Math.sqrt(1 - y * y);
            double turn = i * 2.399963;
            rays[i] = new Vec3(Math.cos(turn) * flat, y, Math.sin(turn) * flat);
        }
        return rays;
    }

    static void tick(Minecraft minecraft, long ticks) {
        Settings settings = Heard.SETTINGS;
        if (minecraft.player == null || minecraft.level == null) {
            here = Surroundings.OPEN;
        } else if (ticks % 10 == 0) {
            here = Surroundings.of(probe(minecraft));
        }
        boolean wanted = settings.on(Settings.EFFECTS) && !settings.map(Settings.EFFECTS_OFF).containsKey(here.key());
        float strength = wanted ? settings.number(Settings.EFFECT_STRENGTH) / 100.0F : 0.0F;
        float occStrength = settings.on(Settings.OCCLUSION) ? settings.number(Settings.OCCLUSION_STRENGTH) / 100.0F : 0.0F;
        float airStrength = settings.on(Settings.AIR_ABSORPTION) ? settings.number(Settings.AIR_ABSORPTION_STRENGTH) / 100.0F : 0.0F;
        float rolloff = settings.number(Settings.ROLLOFF) / 100.0F;
        boolean wantHrtf = settings.on(Settings.EFFECTS) && settings.on(Settings.HRTF);
        if (minecraft.player != null) {
            Vec3 ears = minecraft.player.getEyePosition();
            Echo.setListener(ears.x, ears.y, ears.z, strength, occStrength, airStrength, rolloff, wantHrtf);
        } else {
            Echo.setListener(0, 0, 0, 0.0F, 0.0F, 0.0F, 1.0F, wantHrtf);
        }
        float[] target = wanted ? Echo.target(here, strength) : Echo.plain();
        float[] next = new float[values.length];
        for (int i = 0; i < next.length; i++) {
            next[i] = Math.abs(target[i] - values[i]) < 0.01F ? target[i] : values[i] + (target[i] - values[i]) * 0.2F;
        }
        values = next;
        if (ticks % 2 == 0) {
            boolean valuesChanged = !Arrays.equals(values, sent);
            boolean active = Echo.active();
            if (SpatialAudio.shouldApply(valuesChanged, active, wasActive)) {
                wasActive = active;
                if (valuesChanged) {
                    float[] send = values.clone();
                    sent = send;
                    Mc.onSoundThread(() -> Echo.update(send), Echo::apply);
                } else {
                    Mc.onSoundThread(() -> {}, Echo::apply);
                }
            }
        }
    }

    private static Surroundings.Probe probe(Minecraft minecraft) {
        var level = minecraft.level;
        var player = minecraft.player;
        Vec3 ears = player.getEyePosition();
        BlockPos at = BlockPos.containing(ears);
        var inside = level.getBlockState(at);
        var fluid = inside.getFluidState();
        boolean lava = fluid.is(net.minecraft.world.level.material.Fluids.LAVA)
                || fluid.is(net.minecraft.world.level.material.Fluids.FLOWING_LAVA);
        int hits = 0;
        int natural = 0;
        int wool = 0;
        int leaves = 0;
        double distance = 0;
        for (Vec3 ray : RAYS) {
            BlockHitResult hit = level.clip(new ClipContext(ears, ears.add(ray.scale(REACH)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS) {
                continue;
            }
            hits++;
            distance += hit.getLocation().distanceTo(ears);
            var state = level.getBlockState(hit.getBlockPos());
            if (state.is(BlockTags.LEAVES)) {
                leaves++;
            } else if (state.is(BlockTags.WOOL)) {
                wool++;
            } else if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT)
                    || state.is(Blocks.GRAVEL) || state.is(Blocks.SANDSTONE)) {
                natural++;
            }
        }
        double found = Math.max(1, hits);
        var feet = level.getBlockState(player.blockPosition().below());
        boolean snowy = feet.is(Blocks.SNOW_BLOCK) || level.getBlockState(player.blockPosition()).is(Blocks.SNOW);
        return new Surroundings.Probe(lava, player.isUnderWater(), inside.is(Blocks.POWDER_SNOW),
                level.canSeeSky(at), hits / (double) RAYS.length, distance / found, natural / found, wool / found,
                leaves / found, snowy, Mc.dimension(level).equals("minecraft:the_nether"),
                Mc.dimension(level).equals("minecraft:the_end"), Mc.biome(level, at).equals("minecraft:deep_dark"),
                at.getY());
    }
}
