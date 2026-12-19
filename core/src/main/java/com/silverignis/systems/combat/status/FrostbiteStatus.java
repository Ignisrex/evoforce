package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;

public class FrostbiteStatus extends TimedStatus {

    public static final int DMG_PER_MOVE = 4;

    private int pendingMoves;

    public FrostbiteStatus(float duration) {
        super(StatusType.FROSTBITE, duration, 0.1f);
    }

    @Override
    protected void onApply(StatusContext ctx) {
        listen(ctx, Trigger.ON_MOVE, ev -> pendingMoves++);
    }

    @Override
    protected void onTick(StatusContext ctx) {
        if (pendingMoves == 0) return;
        ctx.damageOwner(type, DMG_PER_MOVE * pendingMoves);
        pendingMoves = 0;
    }
}
