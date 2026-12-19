package com.silverignis.systems.combat;

import com.silverignis.entities.Battlefield;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.systems.BattleTurns;
import com.silverignis.systems.combat.event.DamageEvent;

/** Services shared by all statuses on one combatant for the life of the encounter. */
public record StatusContext(Combatant owner, DamageSystem damage, TriggerBus triggers,
                            Battlefield battlefield, BattleTurns turns, ParticleEngine particles) {
    public void damageOwner(StatusType source, int amount) {
        damage.apply(DamageEvent.fromStatus(owner, amount, source));
    }
}
