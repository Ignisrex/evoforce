package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusType;

/** Reapplication refreshes duration without increasing the effect strength. */
public class TurnStatus extends StackStatus {
    private int revision;

    public TurnStatus(StatusType type, int turns) {
        super(type, turns);
    }

    @Override public void mergeFrom(Status incoming) {
        stacks = incoming.stacks();
        revision++;
    }

    @Override public Lifetime lifetime() { return Lifetime.TURNS; }
    public int revision() { return revision; }
    public void consumeTurn() {
        revision++;
        consumeStacks(1);
    }
}
