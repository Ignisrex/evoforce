package com.silverignis.ui.battle;

import com.silverignis.components.ManaPool;
import com.silverignis.components.ManaStats;
import org.junit.jupiter.api.Test;

import static com.silverignis.ui.battle.ManaCues.Cue.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ManaCuesTest {
    private final ManaPool mana = new ManaPool(new ManaStats(10, 1f));
    private final ManaCues cues = new ManaCues();

    @Test void silentAtBattleOpenAndOncePerUpwardCrossing() {
        assertEquals(NONE, cues.update(mana, false));
        mana.commitStaged(12);
        assertEquals(NONE, cues.update(mana, false));
        mana.update(6.99f);
        assertEquals(NONE, cues.update(mana, false));
        mana.update(.02f);
        assertEquals(READY, cues.update(mana, false));
        assertEquals(NONE, cues.update(mana, false));
        mana.recover(5);
        assertEquals(FULL, cues.update(mana, false));
        assertEquals(NONE, cues.update(mana, false));
        mana.trySpend(2);
        assertEquals(NONE, cues.update(mana, false));
        mana.recover(2);
        assertEquals(FULL, cues.update(mana, false));
    }

    @Test void blockedSelectionDefersUntilBurstEndsWithoutReplaying() {
        mana.drainAll();
        cues.update(mana, false);
        mana.recover(5);
        assertEquals(NONE, cues.update(mana, true));
        assertEquals(READY, cues.update(mana, false));
        assertEquals(NONE, cues.update(mana, true));
        assertEquals(NONE, cues.update(mana, false));
    }

    @Test void aJumpToFullOnlyPlaysFull() {
        mana.drainAll();
        cues.update(mana, false);
        mana.recover(10);
        assertEquals(NONE, cues.update(mana, true));
        assertEquals(FULL, cues.update(mana, false));
    }
}
