package com.itmecasey.barelyheard;

import com.itmecasey.barelyheard.core.Ambience;
import com.itmecasey.barelyheard.core.Muffling;
import com.itmecasey.barelyheard.core.Radar;
import com.itmecasey.barelyheard.core.Settings;
import com.itmecasey.barelyheard.core.SoundIcons;
import com.itmecasey.barelyheard.core.SoundKind;
import com.itmecasey.barelyheard.core.Surroundings;
import com.itmecasey.barelyheard.core.Volumes;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreTest {
    private static final String VILLAGER = "minecraft:entity.villager.ambient";

    @Test
    void lowestSetSliderWins() {
        Settings settings = new Settings();
        assertEquals(100, Volumes.percent(settings, VILLAGER));
        Volumes.set(settings, Volumes.Scope.SOUND, VILLAGER, 150);
        assertEquals(150, Volumes.percent(settings, VILLAGER));
        Volumes.set(settings, Volumes.Scope.FAMILY, "minecraft:entity.villager", 60);
        Volumes.set(settings, Volumes.Scope.MOD, "minecraft", 80);
        assertEquals(60, Volumes.percent(settings, VILLAGER));
        assertEquals(80, Volumes.percent(settings, "minecraft:block.stone.break"));
        Volumes.set(settings, Volumes.Scope.FAMILY, "minecraft:entity.villager", null);
        assertEquals(80, Volumes.percent(settings, VILLAGER));
    }

    @Test
    void families() {
        assertEquals("minecraft:entity.villager", Volumes.family(VILLAGER));
        assertEquals("mod:hum", Volumes.family("mod:hum.loop"));
        assertEquals("mod:beep", Volumes.family("mod:beep"));
    }

    @Test
    void badConfigValuesFallBack() {
        Settings settings = new Settings();
        settings.load(Settings.RADIUS, 9999);
        settings.load(Settings.ENABLED, "yes");
        settings.load(Settings.SOUND_VOLUMES, List.of("junk", "a:b=x"));
        assertEquals(200, settings.number(Settings.RADIUS));
        assertFalse(settings.on(Settings.ENABLED));
        assertEquals(100, Volumes.percent(settings, "a:b"));
    }

    @Test
    void cubeReach() {
        assertTrue(Muffling.reaches(1, 4, 4, 4));
        assertFalse(Muffling.reaches(1, 5, 0, 0));
        assertEquals(64, Muffling.radius(5));
        assertTrue(Muffling.active(Muffling.IGNORE, true));
        assertFalse(Muffling.active(Muffling.NEEDS_SIGNAL, false));
        assertFalse(Muffling.active(Muffling.NEEDS_NO_SIGNAL, true));
    }

    @Test
    void kinds() {
        assertEquals(SoundKind.FOOTSTEPS, SoundKind.of("minecraft:block.stone.step", "players"));
        assertEquals(SoundKind.EXPLOSION, SoundKind.of("minecraft:entity.generic.explode", "blocks"));
        assertEquals(SoundKind.HOSTILE, SoundKind.of("minecraft:entity.zombie.ambient", "HOSTILE"));
    }

    @Test
    void bearingsAreClockwiseFromAhead() {
        assertEquals(0, Radar.bearing(0, 5, 0), 0.001);
        assertEquals(90, Radar.bearing(-5, 0, 0), 0.001);
        assertEquals(0, Radar.bearing(5, 0, -90), 0.001);
    }

    @Test
    void markersMergeExpireAndCap() {
        Radar radar = new Radar();
        radar.add(sound(0, 10, 0));
        radar.add(sound(0.5, 10, 0));
        radar.add(sound(-10, 0, 0));
        List<Radar.Marker> markers = radar.markers(5, 40, 0, 0, 0, 0, 8);
        assertEquals(2, markers.size());
        assertEquals(2, markers.stream().mapToInt(Radar.Marker::count).max().orElse(0));
        assertEquals(1, radar.markers(5, 40, 0, 0, 0, 0, 1).size());
        assertEquals(0, radar.markers(100, 40, 0, 0, 0, 0, 8).size());
    }

    @Test
    void aMovingCreatureKeepsOneMarker() {
        Radar radar = new Radar();
        Object chicken = new Object();
        for (int step = 0; step < 6; step++) {
            radar.add(new Radar.Heard(SoundKind.FOOTSTEPS, "a:step", null, 10 - step * 4, 0, 5, step, 0, false,
                    "a:chicken", chicken));
        }
        radar.add(new Radar.Heard(SoundKind.FRIENDLY, "a:cluck", null, -14, 0, 5, 6, 0, false, "a:chicken", chicken));
        List<Radar.Marker> markers = radar.markers(7, 40, 0, 0, 0, 0, 8);
        assertEquals(1, markers.size());
        assertEquals(1, markers.get(0).count());
        assertEquals("a:cluck", markers.get(0).sound().id());
    }

    @Test
    void placesAreRecognized() {
        assertEquals(Surroundings.OPEN, place(false, true, 0.45, 3, 0.0, 70));
        assertEquals(Surroundings.CAVE, place(false, false, 0.95, 5, 0.9, 20));
        assertEquals(Surroundings.CAVERN, place(false, false, 0.9, 14, 0.9, 0));
        assertEquals(Surroundings.ROOM, place(false, false, 1.0, 3, 0.0, 70));
        assertEquals(Surroundings.MOUNTAINS, place(false, true, 0.4, 4, 0.8, 180));
        assertEquals(Surroundings.UNDERWATER, place(true, false, 1.0, 3, 0.9, 40));
    }

    private static Surroundings place(boolean underwater, boolean sky, double enclosed, double distance,
                                      double natural, int height) {
        return Surroundings.of(new Surroundings.Probe(false, underwater, false, sky, enclosed, distance, natural, 0, 0,
                false, false, false, false, height));
    }

    @Test
    void soundNamesPickTheirPicture() {
        String[][] cases = {{"block.stone.break", "break"}, {"block.wood.place", "place"}, {"block.stone.hit", "hit"},
                {"block.grass.step", "footsteps"}, {"entity.experience_orb.pickup", "xp"}, {"entity.player.levelup", "xp"},
                {"entity.item.pickup", "pickup"}, {"entity.generic.explode", "explosion"},
                {"entity.firework_rocket.blast", "firework"}, {"block.chest.open", "open"},
                {"block.stone_button.click_on", "click"}, {"entity.player.attack.sweep", "attack"},
                {"entity.generic.big_fall", "fall"}, {"entity.arrow.hit_player", "projectile"},
                {"item.bucket.fill_lava", "lava"}, {"block.fire.ambient", "fire"}, {"ambient.cave", "cave"}};
        for (String[] expected : cases) {
            assertEquals(expected[1], SoundIcons.of("minecraft:" + expected[0], SoundKind.OTHER), expected[0]);
        }
        assertEquals("other", SoundIcons.of("minecraft:block.beacon.ambient", SoundKind.OTHER));
        for (String name : SoundIcons.NAMES) {
            assertNotNull(getClass().getResource("/assets/barelyheard/textures/gui/icon/" + name + ".png"), name);
        }
    }

    @Test
    void resetReturnsASoundToNormalUnderALouderGroup() {
        Settings settings = new Settings();
        String id = "minecraft:block.grass.step";
        Volumes.set(settings, Volumes.Scope.FAMILY, Volumes.family(id), 200);
        Volumes.set(settings, Volumes.Scope.SOUND, id, 100);
        Volumes.reset(settings, id);
        assertEquals(Volumes.NORMAL, Volumes.percent(settings, id));
    }

    @Test
    void biomesAndBlocksPickTheirAmbience() {
        assertEquals("dark_forest", Ambience.place("minecraft:dark_forest", false, "minecraft:overworld"));
        assertEquals("taiga", Ambience.place("minecraft:old_growth_pine_taiga", false, "minecraft:overworld"));
        assertEquals("beach", Ambience.place("minecraft:snowy_beach", false, "minecraft:overworld"));
        assertEquals("caves", Ambience.place("minecraft:plains", true, "minecraft:overworld"));
        assertEquals("lush_caves", Ambience.place("minecraft:lush_caves", true, "minecraft:overworld"));
        assertEquals("plains_night", Ambience.bed("plains", true));
        assertEquals(java.util.List.of("caves", "lush_caves", "dripstone_caves", "deep_dark", "nether_wastes",
                "soul_sand_valley", "crimson_forest", "warped_forest", "basalt_deltas", "undergarden", "crystal_caves"),
                Ambience.PLACES.stream().filter(Ambience::underCover).toList());
        assertEquals("beach", Ambience.bed("beach", true));
        assertEquals(java.util.List.of("trunk_creak"), Ambience.calls("forest", false).stream()
                .filter(call -> !call.equals("woodpecker")).toList());
        assertEquals("door_rattle", Ambience.block("oak_door", false).sound());
        assertEquals("trapdoor_rattle", Ambience.block("oak_trapdoor", false).sound());
        assertNull(Ambience.block("furnace", false));
        assertNull(Ambience.block("stone", false));
        assertEquals("warped_forest", Ambience.place("betternether:nether_jungle", false, "minecraft:the_nether"));
        assertEquals("nether_wastes", Ambience.place("other:swampland", false, "minecraft:the_nether"));
        assertEquals("end", Ambience.place("other:umbrella_jungle", false, "minecraft:the_end"));
        assertEquals("savanna", Ambience.place("terralith:brushland", false, "minecraft:overworld"));
        assertEquals("caves", Ambience.place("terralith:brushland", true, "minecraft:overworld"));
        assertEquals(java.util.List.of(), Ambience.moddedBiomes().values().stream()
                .filter(place -> !Ambience.PLACES.contains(place)).toList());
        assertEquals("undergarden", Ambience.place("undergarden:depths", true, "undergarden:undergarden"));
        assertEquals("volcanic", Ambience.place("biomesoplenty:erupting_inferno", false, "minecraft:the_nether"));
        assertEquals("corrupted", Ambience.place("biomesoplenty:ominous_woods", false, "minecraft:overworld"));
        assertEquals("caves", Ambience.place("biomesoplenty:ominous_woods", true, "minecraft:overworld"));
        // every name the code can play has a sound file and can be listed
        for (String place : Ambience.PLACES) {
            for (boolean night : new boolean[] {false, true}) {
                assertSound(Ambience.bed(place, night));
                Ambience.calls(place, night).forEach(this::assertSound);
            }
        }
        Ambience.BLOCKS.forEach(name -> assertSound("b_" + name));
    }

    private void assertSound(String name) {
        assertNotNull(getClass().getResource("/assets/barelyheard/sounds/" + name + ".ogg"), name);
    }

    private static Radar.Heard sound(double x, double z, long time) {
        return new Radar.Heard(SoundKind.HOSTILE, "a:b", null, x, 0, z, time, 0, false, "", null);
    }
}
