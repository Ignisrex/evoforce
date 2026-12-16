package com.silverignis.environment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CaveCrystalsTest {
    @Test
    void pulseIsBoundedAndRepeatsWithoutAJumpForBothPlacements() {
        for (float offset : new float[] {0f, 1.8f}) {
            for (int i = 0; i <= 360; i++) {
                float time = i / 60f;
                float pulse = CaveCrystals.pulseAt(time, offset);
                assertTrue(Math.abs(pulse) <= 1);
                assertEquals(pulse, CaveCrystals.pulseAt(time + 6f, offset), .001f);
            }
        }
        assertNotEquals(CaveCrystals.pulseAt(0, 0), CaveCrystals.pulseAt(0, 1.8f));
    }
}
