package com.silverignis.ui.battle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombatNumberTest {
    @Test void damageSizeGrowsWithComboAndCapsAt120() {
        var n = new CombatNumber();
        n.add(10, false, false);
        n.finishTick(true);
        assertEquals(.77f, n.damageScale(), .001f);
        n.add(110, true, false);
        assertEquals(1.1f, n.damageScale(), .001f);
        n.add(300, true, false);
        assertEquals(1.1f, n.damageScale(), .001f);
    }

    @Test void comboOutlastsNormalLifetimeThenHoldsAndFades() {
        var n = new CombatNumber();
        n.add(7, false, false);
        n.finishTick(true);
        for (int i = 0; i < 90; i++) n.finishTick(true);
        assertEquals(1f, n.alpha());
        n.add(5, true, false);
        n.finishTick(true);
        assertEquals("12", n.text);
        n.finishTick(false);
        for (int i = 0; i < CombatNumber.HOLD; i++) n.finishTick(false);
        assertEquals(1f, n.alpha());
        n.finishTick(false);
        assertTrue(n.alpha() < 1 && n.alpha() > 0);
        for (int i = 1; i < CombatNumber.FADE; i++) n.finishTick(false);
        assertEquals(0f, n.alpha());
    }

    @Test void resetBeforeNextHitEvenWithinSameTick() {
        var n = new CombatNumber();
        n.add(11, false, false);
        n.finishTick(true);
        n.add(4, false, false);
        n.add(3, true, false);
        n.finishTick(false);
        assertEquals("7", n.text);
        n.add(8, true, false);
        assertEquals("8", n.text);
    }

    @Test void healingIgnoresZeroAndReplacesPreviousTick() {
        var n = new CombatNumber();
        n.add(0, false, true);
        assertEquals(0f, n.alpha());
        n.add(8, false, true);
        n.finishTick(false);
        n.add(2, false, true);
        assertEquals("+2", n.text);
    }
}
