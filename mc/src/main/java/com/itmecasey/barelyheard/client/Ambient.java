package com.itmecasey.barelyheard.client;

import com.itmecasey.barelyheard.core.Ambience;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.Surroundings;
import com.itmecasey.barelyheard.version.Mc;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The mod's own ambient sounds: the air of the biome, calls now and then, and the blocks close by. */
final class Ambient {
    private static final int REACH = 8;
    private static final int HEIGHT = 4;
    /** How many of one kind of block, and of all kinds, are heard at once. */
    private static final int PER_KIND = 2;
    private static final int LOOPS = 10;
    private static final float THROUGH_WALLS = 0.35F;
    /** Seconds between calls, on average. */
    private static final int CALL_EVERY = 25;

    private record Found(BlockPos pos, Ambience.Emitter emitter, double distance) {
    }

    private static final Map<String, LoopSound> BEDS = new HashMap<>();
    private static final Map<BlockPos, LoopSound> BLOCKS = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static Object level;

    private Ambient() {
    }

    static void tick(Minecraft minecraft, long ticks) {
        if (minecraft.level != level) {
            // leaving a world or changing dimension stops every sound
            level = minecraft.level;
            BEDS.clear();
            BLOCKS.clear();
        }
        if (minecraft.level == null || minecraft.player == null || minecraft.isPaused() || ticks % 20 != 0) {
            return;
        }
        biome(minecraft);
        blocks(minecraft);
    }

    private static float volume(String key) {
        return Heard.SETTINGS.number(key) / 100.0F;
    }

    private static void biome(Minecraft minecraft) {
        var world = minecraft.level;
        Vec3 ears = minecraft.player.getEyePosition();
        BlockPos at = BlockPos.containing(ears);
        boolean sky = world.canSeeSky(at);
        Surroundings here = Place.here();
        boolean underground = !sky && at.getY() < world.getSeaLevel()
                && (here == Surroundings.CAVE || here == Surroundings.CAVERN || here == Surroundings.DEEP_DARK);
        String place = Heard.SETTINGS.on(Settings.AMBIENT) ? Ambience.place(Mc.biome(world, at), underground, Mc.dimension(world)) : null;
        if (place != null && Heard.SETTINGS.map(Settings.AMBIENT_OFF).containsKey(place)) {
            place = null;
        }
        boolean night = Mc.isNight(world);
        String bed = place == null ? null : Ambience.bed(place, night);
        float level = volume(Settings.AMBIENT_VOLUME);
        if (!Ambience.underCover(place) && !Mc.dimension(world).equals("minecraft:the_nether")) {
            // indoors the outside is heard faintly, and rain covers most of the wildlife
            level *= sky ? 1.0F : 0.35F;
            level *= 1.0F - 0.5F * world.getRainLevel(1.0F);
        }
        if (minecraft.player.isUnderWater()) {
            level *= 0.2F;
        }
        var manager = minecraft.getSoundManager();
        for (var entry : new ArrayList<>(BEDS.entrySet())) {
            if (!entry.getKey().equals(bed)) {
                entry.getValue().target = 0;
            }
            if (entry.getValue().isStopped()) {
                BEDS.remove(entry.getKey());
            }
        }
        if (bed == null) {
            return;
        }
        LoopSound sound = BEDS.get(bed);
        if (sound != null && sound.target > 0 && !manager.isActive(sound)) {
            sound = null;
        }
        if (sound == null) {
            sound = LoopSound.around(Mc.sound("barelyheard:" + bed));
            sound.target = level;
            BEDS.put(bed, sound);
            manager.play(sound);
        }
        sound.target = level;
        // animals go quiet from the first drops of rain
        List<String> calls = Ambience.calls(place, night);
        if (!calls.isEmpty() && world.getRainLevel(1.0F) <= 0 && RANDOM.nextInt(CALL_EVERY) == 0) {
            String call = calls.get(RANDOM.nextInt(calls.size()));
            double turn = RANDOM.nextDouble() * Math.PI * 2;
            double away = 6 + RANDOM.nextDouble() * 8;
            once(minecraft, call, SoundSource.AMBIENT, level, ears.x + Math.cos(turn) * away,
                    ears.y + 1 + RANDOM.nextDouble() * 3, ears.z + Math.sin(turn) * away);
        }
    }

    private static void once(Minecraft minecraft, String name, SoundSource source, float volume, double x, double y,
                             double z) {
        minecraft.getSoundManager().play(new SimpleSoundInstance(Mc.sound("barelyheard:" + name), source, volume,
                0.95F + RANDOM.nextFloat() * 0.1F, SoundInstance.createUnseededRandom(), x, y, z));
    }

    private static boolean off(String sound) {
        return Heard.SETTINGS.map(Settings.BLOCKS_OFF).containsKey(sound);
    }

    /** Whether our own block sound is standing in for this vanilla one. */
    static boolean replaces(String id) {
        String sound = Ambience.replaced(id);
        return sound != null && Heard.SETTINGS.on(Settings.BLOCK_SOUNDS) && !off(sound);
    }

    private static String name(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }

    private static Ambience.Emitter emitter(Minecraft minecraft, BlockPos pos, BlockState state) {
        boolean lit = state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
        Ambience.Emitter emitter = Ambience.block(name(state), lit);
        if (emitter == null) {
            return null;
        }
        // open surfaces only, so a lake or a lava sea is not hundreds of sources
        if (emitter.sound().equals("lava") && !minecraft.level.getBlockState(pos.above()).isAir()) {
            return null;
        }
        if (emitter.sound().equals("water_lap") && !shore(minecraft, pos)) {
            return null;
        }
        return emitter;
    }

    private static boolean shore(Minecraft minecraft, BlockPos pos) {
        var world = minecraft.level;
        if (!world.getBlockState(pos.above()).isAir()) {
            return false;
        }
        for (var side : new BlockPos[] {pos.north(), pos.south(), pos.east(), pos.west()}) {
            BlockState state = world.getBlockState(side);
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static float heard(Minecraft minecraft, Vec3 ears, BlockPos pos) {
        var hit = minecraft.level.clip(new ClipContext(ears, Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, minecraft.player));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos) ? 1.0F : THROUGH_WALLS;
    }

    private static List<Found> around(Minecraft minecraft, Vec3 ears) {
        List<Found> found = new ArrayList<>();
        BlockPos middle = BlockPos.containing(ears);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-REACH, -HEIGHT, -REACH),
                middle.offset(REACH, HEIGHT, REACH))) {
            BlockState state = minecraft.level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            Ambience.Emitter emitter = emitter(minecraft, pos, state);
            if (emitter != null && !off(emitter.sound())) {
                found.add(new Found(pos.immutable(), emitter, ears.distanceToSqr(Vec3.atCenterOf(pos))));
            }
        }
        var world = minecraft.level;
        BlockPos top = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, middle);
        BlockPos roof = top.below();
        // rain on the roof: it is raining, and the highest block over your head is the one the rain lands on
        if (world.isRainingAt(top) && roof.getY() > middle.getY() && roof.getY() - middle.getY() <= 12) {
            String sound = Ambience.roof(name(world.getBlockState(roof)));
            if (!off(sound)) {
                found.add(new Found(roof.immutable(), new Ambience.Emitter(sound, true, 0, Ambience.Weather.ANY), 0));
            }
        }
        found.sort(Comparator.comparingDouble(Found::distance));
        return found;
    }

    private static boolean weather(Minecraft minecraft, Ambience.Weather wanted) {
        return switch (wanted) {
            case ANY -> true;
            case RAIN -> minecraft.level.getRainLevel(1.0F) > 0.2F;
            case THUNDER -> minecraft.level.getThunderLevel(1.0F) > 0.2F;
        };
    }

    private static void blocks(Minecraft minecraft) {
        Vec3 ears = minecraft.player.getEyePosition();
        Map<BlockPos, Found> loops = new HashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        Map<String, Found> calls = new HashMap<>();
        float level = volume(Settings.BLOCKS_VOLUME);
        if (Heard.SETTINGS.on(Settings.BLOCK_SOUNDS)) {
            for (Found found : around(minecraft, ears)) {
                String sound = found.emitter().sound();
                if (!found.emitter().loop()) {
                    calls.putIfAbsent(sound, found);
                } else if (loops.size() < LOOPS && counts.merge(sound, 1, Integer::sum) <= PER_KIND) {
                    loops.put(found.pos(), found);
                }
            }
        }
        var manager = minecraft.getSoundManager();
        for (var entry : new ArrayList<>(BLOCKS.entrySet())) {
            if (!loops.containsKey(entry.getKey())) {
                entry.getValue().target = 0;
            }
            if (entry.getValue().isStopped()) {
                BLOCKS.remove(entry.getKey());
            }
        }
        for (Found found : loops.values()) {
            BlockPos pos = found.pos();
            String id = "barelyheard:b_" + found.emitter().sound();
            // torches are meant to be quiet
            float quiet = found.emitter().sound().endsWith("torch") ? 0.4F : 1.0F;
            float target = level * quiet * heard(minecraft, ears, pos);
            LoopSound sound = BLOCKS.get(pos);
            if (sound != null && (!Mc.soundId(sound).equals(id) || !manager.isActive(sound))) {
                manager.stop(sound);
                sound = null;
            }
            if (sound == null) {
                sound = LoopSound.at(Mc.sound(id), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                sound.target = target;
                BLOCKS.put(pos, sound);
                manager.play(sound);
            }
            sound.target = target;
        }
        for (Found found : calls.values()) {
            Ambience.Emitter emitter = found.emitter();
            BlockPos pos = found.pos();
            // only what the storm can reach rattles
            if (weather(minecraft, emitter.weather()) && RANDOM.nextInt(emitter.seconds()) == 0
                    && (emitter.weather() == Ambience.Weather.ANY || exposed(minecraft, pos))) {
                once(minecraft, "b_" + emitter.sound(), SoundSource.BLOCKS, level * heard(minecraft, ears, pos),
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            }
        }
    }

    private static boolean exposed(Minecraft minecraft, BlockPos pos) {
        for (BlockPos side : new BlockPos[] {pos.above(), pos.north(), pos.south(), pos.east(), pos.west()}) {
            if (minecraft.level.canSeeSky(side)) {
                return true;
            }
        }
        return false;
    }
}
