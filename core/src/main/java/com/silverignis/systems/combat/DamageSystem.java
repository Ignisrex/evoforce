package com.silverignis.systems.combat;

import com.silverignis.components.ActionController;
import com.silverignis.skills.ZoneConfig;
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.event.HealEvent;
import com.silverignis.systems.combat.event.TriggerEvent;

/**
 * Single entry point for HP mutation. No other code path touches Health
 * directly — Player and Enemy expose getHealth() for reads only.
 *
 * Defense uses percent reduction: mitigated = raw * 100 / (100 + defense),
 * floored at 1. See {@link #applyDefense} for the contract.
 */

public class DamageSystem {
    private final TriggerBus bus;

    public DamageSystem(TriggerBus bus){
        this.bus = bus;
    }

    public boolean apply(DamageEvent ev) {
        return resolve(ev).landed();
    }

    public ContactResult resolve(DamageEvent ev) {
        System.out.println("[dmg] target=" + ev.target + " amount=" + ev.amount
            + " alive=" + (ev.target != null && ev.target.isAlive()));
        if(ev.target == null || !ev.target.isAlive())  return ContactResult.NONE;
        if(ev.amount <= 0) return ContactResult.NONE;

        // 1. Defense calc — percent reduction with diminishing returns.
        //    mitigated = max (1, raw * 100 / (100 + defense))
        int defense = ev.target.getStats().getDefense();
        int mitigated = Math.max(ev.minimumAfterDefense, applyDefense(ev.amount, defense));
        ev.amount = share(mitigated, ev.part, ev.parts);
        if (ev.amount <= 0) return ContactResult.NONE;

        if (ev.sourceTag == DamageEvent.Source.SKILL) {
            ContactResult guard = guardResult(ev);
            if (guard.outcome() != ContactResult.Outcome.NO_CONTACT) return guard;
        }

        // 2. Pre-damage hook. Shields/parries can zero ev.amount here.
        bus.fire(new TriggerEvent(Trigger.ON_DAMAGE_TAKEN_PRE, ev.target, ev));
        if (ev.amount <= 0) return ContactResult.ABSORBED;

        //3.Mutation
        var health = ev.target.getHealth();
        int before = health.getCurrent();
        health.damage(ev.amount);
        ev.resolved = before - health.getCurrent();
        if (ev.sourceTag != DamageEvent.Source.STATUS) ev.target.getAnimController().enterHurt();

        // 4. Trigger fan-out. Order: defenders'reaction first then attacker's
        bus.fire(new TriggerEvent(Trigger.ON_DAMAGE_TAKEN, ev.target, ev));
        if (ev.source != null){
            bus.fire(new TriggerEvent(Trigger.ON_HIT_LAND, ev.source, ev));
        }

        // 5. Death detection
        if (ev.target.getHealth().getCurrent() <= 0){
            bus.fire(new TriggerEvent(Trigger.ON_DEATH, ev.target, ev));
            if(ev.source != null){
                bus.fire(new TriggerEvent(Trigger.ON_KILL, ev.source, ev));
            }
            ev.target.getStatusContainer().clear();
            ev.target.getAnimController().enterDeath();
        }

        return ContactResult.HIT;
    }

    public void heal(HealEvent ev){
        if (ev.target == null || !ev.target.isAlive()) return;

        //if target burnt then reduce healing
        if(ev.target.getStatusContainer().has(StatusType.BURN)){
            ev.amount = ev.amount / 2;
        }

        if (ev.amount <= 0) return;
        var health = ev.target.getHealth();
        int before = health.getCurrent();
        health.heal(ev.amount);
        ev.resolved = health.getCurrent() - before;
        bus.fire(new TriggerEvent(Trigger.ON_HEAL, ev.target, ev));
    }

    /** Even split, rounded down; the last part takes the remainder. */
    static int share(int total, int part, int parts) {
        int each = total / parts;
        return part == parts - 1 ? total - each * (parts - 1) : each;
    }

    private static int applyDefense(int rawDamage, int defense){
        if (defense <= 0) return rawDamage;
        return Math.max(1, (rawDamage * 100) / (100 + defense));
    }

    private ContactResult guardResult(DamageEvent ev) {
        ActionController guard = ev.target.getActionController();
        if (!guard.isGuarding()) return ContactResult.NONE;
        // Contact traps bypass block and parry. Shield still reacts in ON_DAMAGE_TAKEN_PRE.
        if (ev.originalSkill != null && ev.originalSkill.getShapeConfig() instanceof ZoneConfig zone
                && zone.activation == ZoneConfig.Activation.ON_CONTACT) return ContactResult.NONE;

        if (!guard.canParry()) {
            bus.fire(new TriggerEvent(Trigger.ON_BLOCK, ev.target, ev));
            return ContactResult.BLOCK;
        }

        guard.parried();
        guard.hitstop(ActionController.PARRY_STOP);
        boolean freezeSource = ev.source != null && ev.originalSkill != null && ev.originalSkill.getHit().freezesCaster();
        if (freezeSource) {
            ev.source.getActionController().hitstop(ActionController.PARRY_STOP);
        }
        bus.fire(new TriggerEvent(Trigger.ON_PARRY, ev.target, ev));
        return new ContactResult(ContactResult.Outcome.PARRY,
            freezeSource ? ActionController.PARRY_STOP : 0, ActionController.PARRY_STOP);
    }
}
