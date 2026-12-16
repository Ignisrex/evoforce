package com.silverignis.ui.cards;

import com.silverignis.components.ManaPool;
import com.silverignis.skills.keywords.Keywords.Condition;
import com.silverignis.skills.keywords.Keywords.Overheat;
import com.silverignis.skills.keywords.Keywords.Surge;

/** Read-only predictions for the player. A queued cast never reserves future mana. */
public enum CardEffect {
    NONE, OVERHEAT, SURGE;

    public static CardEffect next(Condition condition, ManaPool mana, boolean loading,
                                  int loadedCount, boolean previewEnabled) {
        if (!previewEnabled) return NONE;
        if (loading) return queued(condition, loadedCount);
        return condition instanceof Overheat heat && mana.canSpend(heat.cost()) ? OVERHEAT : NONE;
    }

    public static CardEffect queued(Condition condition, int sequenceIndex) {
        return condition instanceof Surge surge && surge.matches(sequenceIndex) ? SURGE : NONE;
    }
}
