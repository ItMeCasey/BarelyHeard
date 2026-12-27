package com.itmecasey.barelyheard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelyheard.core.SpatialAudio;
import org.junit.jupiter.api.Test;

class SpatialAudioTest {
    @Test
    void closeOpenSoundStaysCrispAndFull() {
        SpatialAudio.Params p = SpatialAudio.compute(2.0, 0.0, 1.0F, 1.0F, 1.0F);
        assertEquals(1.0F, p.gain(), 0.01F);
        assertEquals(1.0F, p.gainHf(), 0.01F);
        assertTrue(p.rolloff() > 1.0F);
    }

    @Test
    void distanceRollsOffHighFrequencies() {
        SpatialAudio.Params near = SpatialAudio.compute(5.0, 0.0, 1.0F, 1.0F, 1.0F);
        SpatialAudio.Params far = SpatialAudio.compute(60.0, 0.0, 1.0F, 1.0F, 1.0F);
        assertTrue(far.gainHf() < near.gainHf() * 0.6F, "60m sound should lose substantial highs");
        assertTrue(far.gainHf() >= 0.04F);
    }

    @Test
    void singleSolidWallStronglyMufflesAndReducesVolume() {
        double oneWall = SpatialAudio.occlusionStep(0.0, false, false);
        SpatialAudio.Params p = SpatialAudio.compute(8.0, oneWall, 1.0F, 1.0F, 1.0F);
        assertTrue(p.gain() < 0.45F, "1 solid wall should reduce volume substantially, got " + p.gain());
        assertTrue(p.gainHf() < 0.25F, "1 solid wall should heavily muffle highs, got " + p.gainHf());
    }

    @Test
    void wallOcclusionHeavilyMufflesSound() {
        SpatialAudio.Params open = SpatialAudio.compute(12.0, 0.0, 1.0F, 1.0F, 1.0F);
        SpatialAudio.Params walled = SpatialAudio.compute(12.0, 0.85, 1.0F, 1.0F, 1.0F);
        assertTrue(walled.gain() < open.gain() * 0.6F);
        assertTrue(walled.gainHf() < open.gainHf() * 0.35F);
    }

    @Test
    void zeroStrengthBypassesAllFiltering() {
        SpatialAudio.Params p = SpatialAudio.compute(80.0, 1.0, 0.4F, 0.2F, 0.0F);
        assertEquals(1.0F, p.gain(), 1e-6F);
        assertEquals(1.0F, p.gainHf(), 1e-6F);
        assertEquals(1.0F, p.rolloff(), 1e-6F);
    }

    @Test
    void individualTogglesDisableSpecificEffects() {
        SpatialAudio.Params noOcc = SpatialAudio.compute(12.0, 1.0, 1.0F, 1.0F, 1.0F, 0.0F, 1.0F, 1.0F);
        assertEquals(1.0F, noOcc.gain(), 1e-4F);
        assertEquals(1.0F, noOcc.rolloff(), 1e-4F);

        SpatialAudio.Params noAir = SpatialAudio.compute(80.0, 0.0, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 1.8F);
        assertEquals(1.0F, noAir.gainHf(), 1e-4F);
        assertEquals(1.8F, noAir.rolloff(), 1e-4F);
    }

    @Test
    void doorwayDiffractionAndSpeedOfSoundDelay() {
        double blocked = SpatialAudio.diffract(0.84, 0.84, 0.84);
        double doorway = SpatialAudio.diffract(0.84, 0.0, 0.84);
        assertTrue(doorway < blocked, "open flanking doorway should reduce muffling");

        assertEquals(0, SpatialAudio.delayTicks(10.0, 1.0F));
        assertTrue(SpatialAudio.delayTicks(85.0, 1.0F) >= 4);
        assertEquals(40, SpatialAudio.delayTicks(2000.0, 1.0F));
    }

    @Test
    void activeAndShouldApplyTrackSteadyStateAndTransitions() {
        assertFalse(SpatialAudio.hasEffects(0.0F, 0.0F, 1.0F, 1.0F));
        assertTrue(SpatialAudio.hasEffects(1.0F, 0.0F, 1.0F, 1.0F), "effects stay active in open air for occlusion/air absorption");
        assertTrue(SpatialAudio.hasEffects(0.0F, 0.2F, 1.0F, 1.0F));
        assertTrue(SpatialAudio.hasEffects(0.0F, 0.0F, 0.8F, 1.0F));
        assertTrue(SpatialAudio.hasEffects(0.0F, 0.0F, 1.0F, 0.7F));

        assertFalse(SpatialAudio.shouldApply(false, false, false));
        assertTrue(SpatialAudio.shouldApply(false, true, true), "must apply while active even when room values are unchanged");
        assertTrue(SpatialAudio.shouldApply(false, true, false));
        assertTrue(SpatialAudio.shouldApply(false, false, true), "must apply once when turning off to clear filters");
        assertTrue(SpatialAudio.shouldApply(true, false, false));

        assertFalse(SpatialAudio.hasReverb(0.0F));
        assertFalse(SpatialAudio.hasReverb(0.005F));
        assertFalse(SpatialAudio.hasReverb(Float.NaN));
        assertTrue(SpatialAudio.hasReverb(0.18F));
    }
}
