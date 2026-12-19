package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusType;

public abstract class StackStatus extends Status {
    protected int stacks;

    protected StackStatus(StatusType type, int stacks) {
        super(type);
        if (stacks <= 0) throw new IllegalArgumentException("Expected positive stacks");
        this.stacks = stacks;
    }

    @Override public Lifetime lifetime() { return Lifetime.STACKS; }
    @Override public final int stacks() { return stacks; }
    @Override public void mergeFrom(Status incoming) { stacks += incoming.stacks(); }

    protected final void consumeStacks(int count) {
        if (count <= 0) return;
        stacks = Math.max(0, stacks - count);
        if (stacks == 0) expire();
    }
}
