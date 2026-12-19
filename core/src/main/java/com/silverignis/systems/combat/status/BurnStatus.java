package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;

public class BurnStatus extends PeriodicStackStatus {

    private static final int DMG_PER_TICK = 5;

    public BurnStatus(int stacks) {
        super(StatusType.BURN, stacks);
    }

    @Override
    protected void onTick(StatusContext ctx) {
        ctx.damageOwner(type, DMG_PER_TICK);
    }
}
