package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusType;

public class GravityStatus extends Status {

    public GravityStatus() { super(StatusType.GRAVITY); }

    @Override
    public boolean consumesMoveAttempt() {
        expire();
        return true;
    }
}
