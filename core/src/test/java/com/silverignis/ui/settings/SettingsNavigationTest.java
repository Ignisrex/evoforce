package com.silverignis.ui.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SettingsNavigationTest {
    @Test void immediatePressDelayedRepeatAndRelease() {
        var nav = new SettingsNavigation();
        assertEquals(-1, nav.adjustment(true, false, true, false, 0f));
        assertEquals(0, nav.adjustment(false, false, true, false, .34f));
        assertEquals(-1, nav.adjustment(false, false, true, false, .011f));
        assertEquals(0, nav.adjustment(false, false, true, false, .079f));
        assertEquals(-1, nav.adjustment(false, false, true, false, .002f));
        assertEquals(0, nav.adjustment(false, false, false, false, 1f));
        assertEquals(1, nav.adjustment(false, true, false, false, 0f));
    }
}
