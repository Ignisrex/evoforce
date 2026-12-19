package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;

public class VenomStatus extends StackStatus {

    public static final int DMG_PER_CAST = 6;

    public VenomStatus(int stacks) {
        super(StatusType.VENOM, stacks);
    }

    @Override
    protected void onApply(StatusContext ctx) {
        listen(ctx, Trigger.ON_SKILL_RESOLVED, event -> {
            consumeStacks(1);
            ctx.damageOwner(type, DMG_PER_CAST);
        });
    }
}
