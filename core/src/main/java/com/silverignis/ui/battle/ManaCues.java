package com.silverignis.ui.battle;

import com.silverignis.components.ManaPool;

/** Announce the highest newly available threshold once, after any pending burst. */
final class ManaCues {
    enum Cue { NONE, READY, FULL }

    // A fight opens with a full bar in selection. Only refills should sound.
    private Cue announced = Cue.FULL;

    Cue update(ManaPool mana, boolean burst) {
        if (!mana.canOpenMenu() || mana.getDebt() > 0) {
            announced = Cue.NONE;
            return Cue.NONE;
        }
        Cue available = mana.getCurrent() >= mana.getMax() ? Cue.FULL : Cue.READY;
        if (available == Cue.READY && announced == Cue.FULL) announced = Cue.READY;
        if (burst || available == announced) return Cue.NONE;
        announced = available;
        return available;
    }
}
