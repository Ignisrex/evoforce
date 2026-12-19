package com.silverignis.ui.cards;

import com.silverignis.components.ManaPool;
import com.silverignis.skills.Skill;
import com.silverignis.systems.Encounter;
import com.silverignis.skills.keywords.Keywords.Cultivate;
import com.silverignis.skills.keywords.Keywords.Condition;
import com.silverignis.skills.keywords.Keywords.Overheat;
import com.silverignis.skills.keywords.Keywords.Overcharge;
import com.silverignis.skills.keywords.Keywords.Surge;

/** Read-only predictions for the player. A queued cast never reserves future mana. */
public enum CardEffect {
    NONE, OVERHEAT, SURGE, OVERCHARGE, CULTIVATE;

    public static boolean cultivated(Skill skill, Encounter battle) {
        return skill.getCondition() instanceof Cultivate growth
            && growth.ready(battle.skillVars(), battle.player(), skill.getId());
    }

    public static CardEffect next(Skill skill, Encounter battle, boolean loading,
                                  int loadedCount, boolean previewEnabled) {
        if (!previewEnabled) return NONE;
        if (cultivated(skill, battle)) return CULTIVATE;
        return next(skill.getCondition(), battle.mana(), loading, loadedCount, true, battle.turns().number());
    }

    public static CardEffect queued(Skill skill, int sequenceIndex, Encounter battle) {
        if (cultivated(skill, battle)) return CULTIVATE;
        return queued(skill.getCondition(), sequenceIndex, battle.turns().number());
    }

    static CardEffect next(Condition condition, ManaPool mana, boolean loading,
                                  int loadedCount, boolean previewEnabled, int turn) {
        if (!previewEnabled) return NONE;
        if (loading || condition instanceof Overcharge) return queued(condition, loadedCount, turn);
        return condition instanceof Overheat heat && mana.canSpend(heat.cost()) ? OVERHEAT : NONE;
    }

    static CardEffect queued(Condition condition, int sequenceIndex, int turn) {
        if (condition instanceof Overcharge charge && charge.activeOn(turn)) return OVERCHARGE;
        return condition instanceof Surge surge && surge.matches(sequenceIndex) ? SURGE : NONE;
    }
}
