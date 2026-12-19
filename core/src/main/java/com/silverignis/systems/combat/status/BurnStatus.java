package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;

public class BurnStatus extends TimedStatus {

    private static final int DMG_PER_TICK = 5;

    public BurnStatus(float duration){
        super(StatusType.BURN, duration, 0.5f);
    }

    public void mergeFrom(Status incoming) {
        extendDuration(incoming.getRemaining());
    }

    @Override
    protected void onTick(StatusContext ctx) {
        ctx.damageOwner(type, DMG_PER_TICK);
    }
}
