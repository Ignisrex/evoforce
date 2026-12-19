package com.silverignis.systems.combat.event;

import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.systems.combat.TriggerListener;

/**
 * Payload passed to {@link TriggerListener#onTrigger}.
 *
 * {@code combatant} is the *subject* of the trigger:
 *   - ON_HIT_LAND / ON_KILL → the attacker
 *   - ON_DAMAGE_TAKEN(_PRE) / ON_HEAL / ON_DEATH → the target
 *   - ON_TICK → the owner of the status or aura that ticked
 *   - ON_MOVE → the combatant that completed a voluntary step or outbound skill dash
 *   - ON_GRAVITY_CONSUMED, ON_SAP_TICK: affected combatant
 *   - ON_SKILL_RESOLVED → the caster
 *   - ON_BLOCK / ON_PARRY → the defender whose guard stopped the hit
 *
 * {@code payload} is the contextual event:
 *   - DamageEvent for ON_HIT_LAND, ON_DAMAGE_TAKEN_PRE, ON_DAMAGE_TAKEN, ON_DEATH, ON_KILL,
 *     ON_BLOCK, ON_PARRY (for the last two the amount is what the hit would have dealt)
 *   - HealEvent for ON_HEAL
 *   - null for ON_TICK, ON_MOVE, ON_GRAVITY_CONSUMED, ON_SAP_TICK
 *   - the resolved Skill for ON_SKILL_RESOLVED
 *   - Integer turn number for ON_TURN_START, ON_TURN_END and ON_COMBAT_PHASE_START
 *     (one event per living participant at the start of the batch, player first)
 *
 * Listeners cast {@code payload} to the type they expect for the trigger they
 * subscribed to. This is intentionally untyped (Object) to keep the bus small —
 * the trigger-to-payload mapping is part of the contract, not the type system.
 */

public final class TriggerEvent {

    public final Trigger trigger;
    public final Combatant combatant;
    public final Object payload;

    public TriggerEvent(Trigger trigger, Combatant combatant, Object payload){
        this.trigger = trigger;
        this.combatant = combatant;
        this.payload = payload;
    }
}
