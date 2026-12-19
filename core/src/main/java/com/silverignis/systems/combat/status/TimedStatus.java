package com.silverignis.systems.combat.status;

import com.silverignis.systems.FixedStepClock;
import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.StatusType;

/** Fixed-step countdown for real-time incapacitation. */
public abstract class TimedStatus extends Status {
    private int remaining;

    protected TimedStatus(StatusType type, float seconds) {
        super(type);
        remaining = ticks(seconds);
        if (remaining == 0) expire();
    }

    @Override public Lifetime lifetime() { return Lifetime.TIMED; }

    private static int ticks(float seconds) {
        return seconds > 0f ? Math.max(1, Math.round(seconds / FixedStepClock.DT)) : 0;
    }

    @Override public float getRemaining() { return remaining * FixedStepClock.DT; }

    @Override public void mergeFrom(Status incoming) {
        remaining = Math.max(remaining, ticks(incoming.getRemaining()));
    }

    @Override public final void tick(StatusContext ctx) {
        if (!isExpired() && --remaining == 0) expire();
    }
}
