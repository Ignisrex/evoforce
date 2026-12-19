package com.silverignis.systems.combat.status;

import com.silverignis.components.ManaPool;
import com.silverignis.systems.combat.*;
import com.silverignis.systems.combat.event.HealEvent;
import com.silverignis.systems.combat.event.TriggerEvent;

import java.util.ArrayDeque;

/** Nature leech: each tick feeds the caster's HP; drains the target's mana
 *  when it has a pool (today only the player does — null is fine). */
public class SapStatus extends PeriodicStackStatus {

    public static final int HEAL_PER_TICK = 15;

    // Keep each pulse attributed to the caster who supplied it, even on a shared victim.
    private final ArrayDeque<Combatant> recipients = new ArrayDeque<>();
    private final ManaPool targetPool; // nullable — mana-less victims still feed the heal

    public SapStatus(int stacks, Combatant healTarget, ManaPool targetPool) {
        super(StatusType.SAP, stacks);
        for (int i = 0; i < stacks; i++) recipients.addLast(healTarget);
        this.targetPool = targetPool;
    }

    @Override
    public void mergeFrom(Status incoming) {
        super.mergeFrom(incoming);
        recipients.addAll(((SapStatus) incoming).recipients);
    }

    @Override
    protected void onTick(StatusContext ctx) {
        Combatant healTarget = recipients.removeFirst();
        if (healTarget.isAlive()) ctx.damage().heal(new HealEvent(healTarget, HEAL_PER_TICK));
        if (targetPool != null) targetPool.trySpend(1);
        ctx.triggers().fire(new TriggerEvent(Trigger.ON_SAP_TICK, ctx.owner(), null));
    }
}
