package com.silverignis.systems.staging;

import com.silverignis.skills.Skill;
import com.silverignis.skills.elements.Element;

/** Pure pick-time pricing. Mana stays fractional until it is formatted for display. */
public final class StagingRules {
    private StagingRules() {}

    public enum Failure {
        NONE, EMPTY_HAND, INVALID_SELECTION, CAPACITY_REACHED, INSUFFICIENT_MANA, DEBT_LIMIT_EXCEEDED, CLOSED
    }

    public record Preview(int cost, int chillUsed, boolean prepaid, float projectedDebt, Failure failure) {
        public boolean allowed() { return failure == Failure.NONE; }
    }

    static Preview preview(Skill skill, boolean prepaid, int availableChill,
                           float remaining, boolean full) {
        int cost = prepaid ? 0 : skill.getManaCost();
        int chill = skill.getElement() == Element.ICE ? Math.min(cost, availableChill) : 0;
        cost -= chill;
        float debt = Math.max(0f, cost - remaining);
        Failure failure = Failure.NONE;
        if (full) failure = Failure.CAPACITY_REACHED;
        // A free pick cannot increase an existing shortfall. Paid picks must cover the total.
        else if (cost > 0 && debt > skill.getDebt()) {
            failure = skill.getDebt() > 0 ? Failure.DEBT_LIMIT_EXCEEDED : Failure.INSUFFICIENT_MANA;
        }
        return new Preview(cost, chill, prepaid, debt, failure);
    }
}
