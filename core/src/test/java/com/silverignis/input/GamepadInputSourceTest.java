package com.silverignis.input;

import org.junit.jupiter.api.Test;

import static com.silverignis.input.GamepadInputSource.stickActive;
import static org.junit.jupiter.api.Assertions.*;

class GamepadInputSourceTest {
    @Test void stickPressAndReleaseHaveSeparateThresholds() {
        assertFalse(stickActive(.35f, false));
        assertTrue(stickActive(.36f, false));
        assertTrue(stickActive(.30f, true));
        assertFalse(stickActive(.25f, true));
        assertFalse(stickActive(.30f, false));
    }

    @Test void reversalReleasesOldDirectionAndActivatesOppositeImmediately() {
        float axis = -.4f;
        assertFalse(stickActive(axis, true));
        assertTrue(stickActive(-axis, false));
    }
}
