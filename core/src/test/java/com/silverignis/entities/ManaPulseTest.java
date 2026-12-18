package com.silverignis.entities;

import com.silverignis.components.ManaPool;
import com.silverignis.components.ManaStats;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ManaPulseTest {
    private final ManaPool mana = new ManaPool(new ManaStats(10, 1f));
    private final ManaPulse pulse = new ManaPulse();

    @Test void doubleBeatRepeatsWhileFull() {
        pulse.update(mana, .22f);
        float peak = pulse.strength();
        pulse.update(mana, .41f);
        float echo = pulse.strength();
        pulse.update(mana, .37f);
        assertTrue(peak > echo && echo > pulse.strength());
        pulse.update(mana, 1.22f);
        assertEquals(peak, pulse.strength(), .001f);
    }

    @Test void spendingClearsImmediatelyAndRefillRestartsTheBeat() {
        pulse.update(mana, .63f);
        mana.trySpend(1);
        pulse.update(mana, .01f);
        assertEquals(0f, pulse.strength());
        mana.update(.99f);
        pulse.update(mana, .1f);
        assertEquals(0f, pulse.strength());
        mana.update(.02f);
        pulse.update(mana, .22f);
        assertEquals(1f, pulse.strength(), .001f);
    }
}
