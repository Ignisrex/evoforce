package com.silverignis.systems.combat.status;

import com.silverignis.systems.FixedStepClock;
import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.StatusType;

/** Fixed-step duration and optional periodic work. Refresh never restarts the interval. */
public abstract class TimedStatus extends Status {
    private final boolean timed;
    private int remaining;
    private final int interval;
    private int elapsed;

    protected TimedStatus(StatusType type, float seconds, float intervalSeconds) {
        this(type, Lifetime.TIMED, intervalSeconds);
        resetDuration(seconds);
        if (remaining == 0) expire();
    }

    /** An event-consumed charge can still perform periodic work without a timeout. */
    protected TimedStatus(StatusType type, Lifetime lifetime, float intervalSeconds) {
        super(type);
        timed = lifetime == Lifetime.TIMED;
        interval = ticks(intervalSeconds);
    }

    @Override public Lifetime lifetime() { return timed ? Lifetime.TIMED : Lifetime.PERSISTENT; }

    private static int ticks(float seconds) {
        return seconds > 0f ? Math.max(1, Math.round(seconds / FixedStepClock.DT)) : 0;
    }

    protected final void resetDuration(float seconds) { remaining = ticks(seconds); }
    protected final void extendDuration(float seconds) { remaining += ticks(seconds); }
    @Override public float getRemaining() { return remaining * FixedStepClock.DT; }

    @Override public void mergeFrom(Status incoming) {
        remaining = Math.max(remaining, ticks(incoming.getRemaining()));
    }

    @Override public final void tick(StatusContext ctx) {
        if (isExpired()) return;
        if (timed) remaining--;
        if (interval > 0 && ++elapsed == interval) {
            elapsed = 0;
            onTick(ctx);
        }
        if (timed && remaining <= 0) expire();
    }

    protected void onTick(StatusContext ctx) {}
}
