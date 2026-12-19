package com.silverignis.systems.combat.status;

import com.silverignis.systems.FixedStepClock;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.StatusType;

/** A stack pays for each pulse. Adding stacks never postpones the next pulse. */
public abstract class PeriodicStackStatus extends StackStatus {
    private final int interval;
    private int elapsed;

    protected PeriodicStackStatus(StatusType type, int stacks) {
        this(type, stacks, 1f);
    }

    protected PeriodicStackStatus(StatusType type, int stacks, float intervalSeconds) {
        super(type, stacks);
        interval = Math.round(intervalSeconds / FixedStepClock.DT);
        if (interval < 1) throw new IllegalArgumentException("Expected positive tick interval");
    }

    @Override public final void tick(StatusContext ctx) {
        if (isExpired() || ++elapsed < interval) return;
        elapsed = 0;
        onTick(ctx);
        consumeStacks(1);
    }

    protected abstract void onTick(StatusContext ctx);
}
