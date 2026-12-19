package com.silverignis.systems.combat;

import com.silverignis.systems.combat.event.DamageEvent;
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
        var ctx = new StatusContext(null, damage, bus, null, null);
        for (int i = 0; i < 60; i++) poison.tick(ctx);
        assertTrue(poison.isExpired());
    }
}
