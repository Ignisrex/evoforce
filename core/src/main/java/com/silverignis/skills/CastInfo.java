package com.silverignis.skills;

import com.silverignis.skills.slots.SlotKey;

public record CastInfo(SlotKey fromSlot, int sequenceIndex, int turn) {

    /** Queued cards acquire their turn only when execution begins. */
    public CastInfo(SlotKey fromSlot, int sequenceIndex) {
        this(fromSlot, sequenceIndex, 0);
    }

    public CastInfo onTurn(int number) {
        return new CastInfo(fromSlot, sequenceIndex, number);
    }

    public static final CastInfo DIRECT = new CastInfo(null, -1);

    public boolean fromSequence() { return sequenceIndex >= 0; }
}
