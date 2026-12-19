package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;
import com.silverignis.systems.combat.event.HealEvent;

public class RegenStatus extends TimedStatus {

    private final int healPerTick;

    public RegenStatus(float duration, int healPerTick) {
        super(StatusType.REGEN, duration, 0.5f);
        this.healPerTick = healPerTick;
    }

    public int healPerTick() { return healPerTick; }

    @Override
    protected void onTick(StatusContext ctx) {
        ctx.damage().heal(new HealEvent(ctx.owner(), healPerTick));
    }
}
