package com.silverignis.systems.combat;

import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.status.CombustionStatus;
import com.silverignis.systems.combat.status.PoisonStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StatusDamageTest {
    @Test void poisonReportsItsSourceBeforeLosingTheLastStack() {
        var poison = new PoisonStatus(1);
        var bus = new TriggerBus();
        var damage = new DamageSystem(bus) {
            @Override public boolean apply(DamageEvent event) {
                assertEquals(DamageEvent.Source.STATUS, event.sourceTag);
                assertEquals(StatusType.POISON, event.sourceStatus);
                assertEquals(1, poison.stacks());
                return true;
            }
        };
        poison.tick(1f, null, damage, bus, null, null);
        assertTrue(poison.isExpired());
    }

    @Test void combustionTakesTwoSingleStackApplications() {
        var ember = new CombustionStatus(1);
        ember.tick(.11f, null, null, null, null, null);
        assertFalse(ember.isExpired());
        assertTrue(ember.stacks() < CombustionStatus.DETONATE_THRESHOLD);
        ember.mergeFrom(new CombustionStatus(1));
        assertEquals(CombustionStatus.DETONATE_THRESHOLD, ember.stacks());
    }
}
