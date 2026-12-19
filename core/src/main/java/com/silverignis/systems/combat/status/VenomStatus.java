package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;

public class VenomStatus extends TimedStatus {

    public static final int DMG_PER_CAST = 6;

    private int pendingCasts;

    public VenomStatus(float duration) {
        super(StatusType.VENOM, duration, 0.1f);
    }

    @Override
    protected void onApply(StatusContext ctx) {
        listen(ctx, Trigger.ON_SKILL_RESOLVED, ev -> pendingCasts++);
    }

    @Override
    protected void onTick(StatusContext ctx) {
        if (pendingCasts == 0) return;
        ctx.damageOwner(type, DMG_PER_CAST * pendingCasts);
        pendingCasts = 0;
    }
}
