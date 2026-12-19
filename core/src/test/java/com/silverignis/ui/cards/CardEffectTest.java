package com.silverignis.ui.cards;

import com.silverignis.components.ManaPool;
import com.silverignis.components.ManaStats;
import com.silverignis.skills.CastInfo;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.skills.slots.SlotKey;
import org.junit.jupiter.api.Test;

import static com.silverignis.ui.cards.CardEffect.*;
import static org.junit.jupiter.api.Assertions.*;

class CardEffectTest {
    private final ManaPool mana = new ManaPool(new ManaStats(10, 1f));
    private final Keywords.Overheat heat = new Keywords.Overheat(3);
    private final Keywords.Surge surge = new Keywords.Surge(3);

    @Test
    void overheatPreviewTracksExactThresholdWithoutSpending() {
        mana.drainAll();
        mana.recover(2);
        mana.update(0.75f);
        assertEquals(NONE, next(heat, mana, false, 0, true, 1));
        mana.update(0.25f);
        assertEquals(OVERHEAT, next(heat, mana, false, 0, true, 1));
        assertEquals(3f, mana.getCurrent());
        assertTrue(mana.trySpend(heat.cost()));
        assertEquals(NONE, next(heat, mana, false, 0, true, 1));
    }

    @Test
    void futureManaIsNeverPromised() {
        assertEquals(NONE, next(heat, mana, true, 0, true, 1));
        assertEquals(NONE, queued(heat, 0, 1));
        assertEquals(NONE, next(heat, mana, false, 0, false, 1));
        assertEquals(NONE, next(null, mana, false, 0, true, 1));
        assertEquals(NONE, queued(null, 2, 1));
        assertEquals(10f, mana.getCurrent());
    }

    @Test
    void thirdLoadMatchesSequenceResolution() {
        assertFalse(Keywords.surge(CastInfo.DIRECT, surge));
        assertEquals(NONE, next(surge, mana, false, 2, true, 1));
        assertEquals(NONE, next(surge, mana, true, 2, false, 1));
        for (int i = 0; i < 5; i++) {
            CardEffect expected = i == 2 ? SURGE : NONE;
            assertEquals(expected, next(surge, mana, true, i, true, 1));
            assertEquals(expected, queued(surge, i, 1));
            assertEquals(expected == SURGE, Keywords.surge(new CastInfo(SlotKey.X, i), surge));
        }
    }

    @Test
    void overchargeUsesExecutionTurnForDirectAndLoadedCards() {
        var charge = new Keywords.Overcharge(4);
        assertThrows(IllegalArgumentException.class, () -> new Keywords.Overcharge(0));
        var pending = new CastInfo(SlotKey.B, 2);
        var early = CastInfo.DIRECT.onTurn(3);
        assertEquals(NONE, queued(charge, 2, 3));
        assertEquals(NONE, next(charge, mana, false, 0, true, 3));
        mana.drainAll();
        for (int turn : new int[]{4, 5, 12}) {
            assertEquals(OVERCHARGE, next(charge, mana, false, 0, true, turn));
            assertEquals(OVERCHARGE, next(charge, mana, true, 2, true, turn));
            assertEquals(OVERCHARGE, queued(charge, 2, turn));
            assertEquals(NONE, next(charge, mana, false, 0, false, turn));
            var cast = pending.onTurn(turn);
            assertTrue(charge.activeOn(cast.turn()));
            assertTrue(Keywords.surge(cast, surge));
            assertFalse(charge.activeOn(early.turn()));
        }
    }
}
