package com.silverignis.systems.combat.status;

import com.silverignis.systems.FixedStepClock;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.StatusType;

/** A stack pays for each pulse. Adding stacks never postpones the next pulse. */
public abstract class PeriodicStackStatus extends StackStatus {
    private static final int INTERVAL = Math.round(1f / FixedStepClock.DT);
    private int elapsed;

    protected PeriodicStackStatus(StatusType type, int stacks) {
        super(type, stacks);
    }

    @Override public final void tick(StatusContext ctx) {
        if (isExpired() || ++elapsed < INTERVAL) return;
        elapsed = 0;
        onTick(ctx);
        consumeStacks(1);
    }

    protected abstract void onTick(StatusContext ctx);
}
