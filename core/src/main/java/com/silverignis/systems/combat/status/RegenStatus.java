package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;
import com.silverignis.systems.combat.event.HealEvent;

import java.util.ArrayDeque;

public class RegenStatus extends PeriodicStackStatus {

    private final ArrayDeque<Integer> healing = new ArrayDeque<>();

    public RegenStatus(int stacks, int healPerTick) {
        super(StatusType.REGEN, stacks, 0.5f);
        for (int i = 0; i < stacks; i++) healing.addLast(healPerTick);
    }

    public int healPerTick() { return healing.getFirst(); }

    @Override
    public void mergeFrom(Status incoming) {
        super.mergeFrom(incoming);
        healing.addAll(((RegenStatus) incoming).healing);
    }

    @Override
    protected void onTick(StatusContext ctx) {
        ctx.damage().heal(new HealEvent(ctx.owner(), healPerTick()));
        healing.removeFirst();
    }
}
