package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.StatusType;

public class GravityStatus extends TimedStatus {

    public GravityStatus() { super(StatusType.GRAVITY, Lifetime.PERSISTENT, 0f); }

    public GravityStatus(float duration) {
        super(StatusType.GRAVITY, duration, 0f);
    }

    @Override
    public boolean consumesMoveAttempt() {
        expire();
        return true;
    }
}
