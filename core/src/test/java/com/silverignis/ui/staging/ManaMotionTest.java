package com.silverignis.ui.staging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ManaMotionTest {
    @Test
    void openingSnapsAndRapidUndoRetargetsWithoutJumping() {
        var motion = new ManaMotion();
        motion.target(5.25f, 3.25f, true);
        assertEquals(5.25f, motion.available());
        assertFalse(motion.advance(1f));
        motion.target(3.25f, 0, false);
        motion.advance(0.06f);
        float balance = motion.available(), preview = motion.after();
        assertTrue(balance > 3.25f && balance < 5.25f);
        motion.target(5.25f, 5.25f, false);
        assertEquals(balance, motion.available(), 0.0001f);
        assertEquals(preview, motion.after(), 0.0001f);
        motion.advance(0.18f);
        assertEquals(5.25f, motion.available());
        assertEquals(5.25f, motion.after());
        assertFalse(motion.advance(1f));
    }

    @Test
    void forecastChangesDoNotRestartUnchangedTargets() {
        var motion = new ManaMotion();
        motion.target(4, 2, true);
        motion.target(4, 0, false);
        motion.advance(0.04f);
        motion.target(4, 0, false);
        motion.advance(0.046f);
        assertEquals(4f, motion.available());
        assertEquals(0f, motion.after());
    }
}
