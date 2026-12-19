package com.silverignis.systems.combat.status;

import com.silverignis.components.ManaPool;
import com.silverignis.systems.combat.*;
import com.silverignis.systems.combat.event.HealEvent;
import com.silverignis.systems.combat.event.TriggerEvent;
import com.silverignis.systems.combat.Trigger;

/** Nature leech: each tick feeds the caster's HP; drains the target's mana
 *  when it has a pool (today only the player does — null is fine). */
public class SapStatus extends TimedStatus {

    public static final int HEAL_PER_TICK = 15;

    private final Combatant healTarget;
    private final ManaPool targetPool; // nullable — mana-less victims still feed the heal

    public SapStatus(Combatant healTarget, ManaPool targetPool) {
        super(StatusType.SAP, 3f, 1f);
        this.healTarget = healTarget;
        this.targetPool = targetPool;
    }

    @Override
    protected void onTick(StatusContext ctx) {
        if (healTarget.isAlive()) ctx.damage().heal(new HealEvent(healTarget, HEAL_PER_TICK));
        if (targetPool != null) targetPool.trySpend(1);
        ctx.triggers().fire(new TriggerEvent(Trigger.ON_SAP_TICK, ctx.owner(), null));
    }
}
