package com.silverignis.skills;

import com.silverignis.skills.slots.SlotKey;

public record CastInfo(SlotKey fromSlot, int sequenceIndex, int turn, SkillTargeting.StrikeGeometry strike) {

    /** Queued cards acquire their turn only when execution begins. */
    public CastInfo(SlotKey fromSlot, int sequenceIndex) {
        this(fromSlot, sequenceIndex, 0, null);
    }

    public CastInfo onTurn(int number) {
        return new CastInfo(fromSlot, sequenceIndex, number, strike);
    }

    public CastInfo withStrike(SkillTargeting.StrikeGeometry pattern) {
        return new CastInfo(fromSlot, sequenceIndex, turn, pattern);
    }

    public static final CastInfo DIRECT = new CastInfo(null, -1);

    public boolean fromSequence() { return sequenceIndex >= 0; }
}
