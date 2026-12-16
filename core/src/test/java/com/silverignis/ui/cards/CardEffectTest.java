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
        assertEquals(NONE, next(heat, mana, false, 0, true));
        mana.update(0.25f);
        assertEquals(OVERHEAT, next(heat, mana, false, 0, true));
        assertEquals(3f, mana.getCurrent());
        assertTrue(mana.trySpend(heat.cost()));
        assertEquals(NONE, next(heat, mana, false, 0, true));
    }

    @Test
    void futureManaIsNeverPromised() {
        assertEquals(NONE, next(heat, mana, true, 0, true));
        assertEquals(NONE, queued(heat, 0));
        assertEquals(NONE, next(heat, mana, false, 0, false));
        assertEquals(NONE, next(null, mana, false, 0, true));
        assertEquals(NONE, queued(null, 2));
        assertEquals(10f, mana.getCurrent());
    }

    @Test
    void thirdLoadMatchesSequenceResolution() {
        assertFalse(Keywords.surge(CastInfo.DIRECT, surge));
        assertEquals(NONE, next(surge, mana, false, 2, true));
        assertEquals(NONE, next(surge, mana, true, 2, false));
        for (int i = 0; i < 5; i++) {
            CardEffect expected = i == 2 ? SURGE : NONE;
            assertEquals(expected, next(surge, mana, true, i, true));
            assertEquals(expected, queued(surge, i));
            assertEquals(expected == SURGE, Keywords.surge(new CastInfo(SlotKey.X, i), surge));
        }
    }
}
