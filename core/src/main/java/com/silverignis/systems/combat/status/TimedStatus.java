package com.silverignis.systems.combat.status;

import com.silverignis.systems.FixedStepClock;
import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.StatusType;

/** Fixed-step duration and optional periodic work. Refresh never restarts the interval. */
public abstract class TimedStatus extends Status {
    private int remaining;
    private final int interval;
    private int elapsed;

    protected TimedStatus(StatusType type, float seconds, float intervalSeconds) {
        super(type);
        interval = ticks(intervalSeconds);
        resetDuration(seconds);
        if (remaining == 0) expire();
    }

    @Override public Lifetime lifetime() { return Lifetime.TIMED; }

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
        remaining--;
        if (interval > 0 && ++elapsed == interval) {
            elapsed = 0;
            onTick(ctx);
        }
        if (remaining <= 0) expire();
    }

    protected void onTick(StatusContext ctx) {}
}
