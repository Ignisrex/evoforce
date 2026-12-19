package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;

public class FrostbiteStatus extends StackStatus {

    public static final int DMG_PER_MOVE = 4;

    public FrostbiteStatus(int stacks) {
        super(StatusType.FROSTBITE, stacks);
    }

    @Override
    protected void onApply(StatusContext ctx) {
        listen(ctx, Trigger.ON_MOVE, event -> {
            consumeStacks(1);
            ctx.damageOwner(type, DMG_PER_MOVE);
        });
    }
}
