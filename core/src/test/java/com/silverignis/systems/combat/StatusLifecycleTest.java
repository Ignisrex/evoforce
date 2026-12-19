package com.silverignis.systems.combat;

import com.silverignis.skills.effects.Effect;
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.event.TriggerEvent;
import com.silverignis.systems.combat.status.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.silverignis.systems.combat.StatusType.*;
import static com.silverignis.systems.combat.Trigger.ON_DAMAGE_TAKEN_PRE;
import static org.junit.jupiter.api.Assertions.*;

class StatusLifecycleTest {
    private final TriggerBus bus = new TriggerBus();
    private final StatusContainer statuses = new StatusContainer(null);
    private final List<Integer> damage = new ArrayList<>();

    StatusLifecycleTest() {
        DamageSystem dmg = new DamageSystem(bus) {
            @Override public boolean apply(DamageEvent event) {
                damage.add(event.amount);
                return true;
            }
        };
        statuses.bind(new StatusContext(null, dmg, bus, null, null));
    }

    private void advance(int ticks) {
        for (int i = 0; i < ticks; i++) statuses.tick();
    }

    private int hit(DamageEvent.Source source) {
        var damage = new DamageEvent(null, null, 10, source, null);
        bus.fire(new TriggerEvent(ON_DAMAGE_TAKEN_PRE, null, damage));
        return damage.amount;
    }

    @Test void applicationsValidateImmediatelyAndCreateIndependentInstances() {
        assertThrows(IllegalArgumentException.class, () -> Effect.turns(STUN, 3));
        assertThrows(IllegalArgumentException.class, () -> Effect.stacks(POISON, 0));
        assertThrows(IllegalArgumentException.class, () -> Effect.timed(POISON, 6));
        assertThrows(IllegalArgumentException.class, () -> Effect.timed(STUN, Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> Effect.apply(BURN));
        assertThrows(IllegalArgumentException.class, () -> Effect.timed(BURN, 1));
        assertThrows(IllegalArgumentException.class, () -> Effect.regen(0, 6));
        assertThrows(IllegalArgumentException.class, () -> Effect.stacks(BURN, 1).chance(101));
        Effect poison = Effect.stacks(POISON, 3);
        assertNotSame(poison.createStatus(), poison.createStatus());
        assertEquals(30, poison.chance(30).getChance());
        assertEquals(100, poison.getChance());
    }

    @Test void actionChargesMergeAndSpendOnceEvenDuringRepeatedEvents() {
        for (var type : List.of(VENOM, FROSTBITE)) {
            var trigger = type == VENOM ? Trigger.ON_SKILL_RESOLVED : Trigger.ON_MOVE;
            var charge = Effect.stacks(type, 1);
            assertThrows(IllegalArgumentException.class, () -> Effect.timed(type, 1));
            statuses.apply(charge.createStatus());
            statuses.apply(charge.createStatus());
            advance(1200);
            assertEquals(2, statuses.get(type).stacks());
            for (int i = 0; i < 3; i++) bus.fire(new TriggerEvent(trigger, null, null));
            assertFalse(statuses.has(type));
        }
        assertEquals(List.of(6, 6, 4, 4), damage);
    }

    @Test void poisonMergePreservesElapsedTicksAndUsesNewStackCount() {
        statuses.apply(new PoisonStatus(3));
        advance(48);
        statuses.apply(new PoisonStatus(2));
        advance(11);
        assertTrue(damage.isEmpty());
        advance(1);
        assertEquals(List.of(15), damage);
        assertEquals(4, statuses.get(POISON).stacks());
        advance(240);
        assertEquals(List.of(15, 12, 9, 6, 3), damage);
        assertFalse(statuses.has(POISON));
    }

    @Test void burnMergePreservesTheOneSecondPulse() {
        statuses.apply(new BurnStatus(1));
        advance(59);
        assertTrue(damage.isEmpty());
        statuses.apply(new BurnStatus(1));
        advance(1);
        assertEquals(List.of(5), damage);
        advance(60);
        assertEquals(List.of(5, 5), damage);
        assertFalse(statuses.has(BURN));
    }

    @Test void shieldOnlyBlocksOneQualifyingHitEvenInTheSameTick() {
        var shield = statuses.apply(new ShieldStatus());
        assertSame(shield, statuses.apply(new ShieldStatus()));
        assertEquals(10, hit(DamageEvent.Source.PANEL));
        assertEquals(10, hit(DamageEvent.Source.STATUS));
        assertEquals(0, hit(DamageEvent.Source.SKILL));
        assertFalse(statuses.has(SHIELD));
        assertEquals(10, hit(DamageEvent.Source.SKILL));
        var replacement = statuses.apply(new ShieldStatus());
        assertNotSame(shield, replacement);
        advance(900);
        assertEquals(0, hit(DamageEvent.Source.SKILL));
        assertEquals(10, hit(DamageEvent.Source.SKILL));
    }

    @Test void cleansingAndClearingDetachListenersOnceEvenDuringDispatch() {
        var removed = new ArrayList<StatusType>();
        bus.subscribe(ON_DAMAGE_TAKEN_PRE, null, event -> statuses.remove(SHIELD));
        statuses.apply(new ShieldStatus() {
            @Override protected void onRemove(StatusContext ctx) { removed.add(getType()); }
        });
        assertEquals(10, hit(DamageEvent.Source.SKILL));
        statuses.clear();
        assertEquals(List.of(SHIELD), removed);
        statuses.apply(Effect.apply(SHIELD).createStatus());
        advance(600);
        assertTrue(statuses.has(SHIELD));
        statuses.clear();
        assertEquals(10, hit(DamageEvent.Source.SKILL));
    }

    @Test void turnEffectsRefreshWithoutStackingOrDecayingInCombatTime() {
        for (var type : List.of(POWER_UP, MAGIC_UP, MIASMA)) {
            int turns = type == MIASMA ? 2 : 3;
            var effect = Effect.turns(type, turns);
            var active = statuses.apply(effect.createStatus());
            assertThrows(IllegalArgumentException.class, () -> Effect.timed(type, 1));
            assertSame(active, statuses.apply(effect.createStatus()));
            advance(1200);
            assertEquals(turns, active.stacks());
            for (int i = 1; i < turns; i++) statuses.captureTurnEnd().consumeDurations();
            assertEquals(1, active.stacks());
            statuses.apply(effect.createStatus());
            assertEquals(turns, active.stacks());
            for (int i = 0; i < turns; i++) statuses.captureTurnEnd().consumeDurations();
            assertFalse(statuses.has(type));
        }
    }

    @Test void turnEndUsesOriginalTypesAndSkipsRefreshedReplacedAndNewEffects() {
        statuses.apply(new TurnStatus(POWER_UP, 1));
        statuses.apply(new TurnStatus(MAGIC_UP, 1));
        statuses.apply(new Status(MIASMA) {
            @Override protected void onTurnEnd(StatusContext ctx, Set<StatusType> active) {
                assertEquals(Set.of(POWER_UP, MAGIC_UP, MIASMA), active);
            }
        });
        var end = statuses.captureTurnEnd();
        statuses.remove(MAGIC_UP);
        statuses.apply(new TurnStatus(MAGIC_UP, 3));
        statuses.apply(new TurnStatus(POWER_UP, 3));
        statuses.apply(new TurnStatus(VENOM, 2));
        end.resolve();
        end.consumeDurations();
        assertEquals(3, statuses.get(POWER_UP).stacks());
        assertEquals(3, statuses.get(MAGIC_UP).stacks());
        assertEquals(2, statuses.get(VENOM).stacks());
    }

    @Test void fullFreezeApplicationAlsoWorksOnPartialBuildup() {
        statuses.apply(Effect.stacks(FREEZE, 1).createStatus());
        statuses.apply(Effect.stacks(FREEZE, 3).createStatus());
        assertTrue(statuses.blocksCasting());
        assertFalse(statuses.has(FREEZE));
        assertTrue(statuses.has(FROZEN));
        advance(179);
        statuses.apply(new FreezeStatus(3));
        assertTrue(statuses.blocksMovement());
        advance(1);
        assertFalse(statuses.has(FREEZE));
        assertFalse(statuses.has(FROZEN));
        assertFalse(statuses.blocksCasting());
    }

    @Test void chargesPersistWithoutStacking() {
        for (var type : List.of(GRAVITY, CONDUCTIVE, SHIELD)) {
            var effect = Effect.apply(type);
            assertSame(statuses.apply(effect.createStatus()), statuses.apply(effect.createStatus()));
            assertThrows(IllegalArgumentException.class, () -> Effect.timed(type, 1));
        }
        advance(900);
        assertTrue(statuses.has(CONDUCTIVE));
        assertTrue(statuses.consumeMoveAttempt());
        assertFalse(statuses.consumeMoveAttempt());
    }

    @Test void timedAndPersistentLifetimesAreIndependent() {
        statuses.apply(new StunStatus(1.5f));
        var chill = new ChillStatus(2);
        statuses.apply(chill);
        advance(89);
        assertTrue(statuses.blocksCasting());
        advance(1);
        assertFalse(statuses.blocksCasting());
        assertEquals(2, chill.stacks());
        chill.consume(2);
        assertFalse(statuses.has(CHILL));
    }
}
