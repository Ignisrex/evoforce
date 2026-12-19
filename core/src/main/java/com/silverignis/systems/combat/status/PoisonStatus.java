package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;

public class PoisonStatus extends PeriodicStackStatus {

    private static final int DMG_PER_STACK = 3;

    public PoisonStatus(int stacks) {
        super(StatusType.POISON, stacks);
    }

    @Override
    protected void onTick(StatusContext ctx) {
        ctx.damageOwner(type, DMG_PER_STACK * stacks);
    }
}
