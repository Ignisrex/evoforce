package com.silverignis.systems;

import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.event.TriggerEvent;

import java.util.ArrayList;
import java.util.List;

/** Shared encounter clock. Only Encounter drives transitions, never the HUD or a simulation timer. */
public final class BattleTurns {
    public enum Phase { NEW, PLANNING, COMBAT, FINISHED }

    private final BattleState battle;
    private final TriggerBus events;
    private Phase phase = Phase.NEW;
    private int number;
    private boolean resolving;

    BattleTurns(BattleState battle, TriggerBus events) {
        this.battle = battle;
        this.events = events;
    }

    public int number() { return number; }
    public Phase phase() { return phase; }
    public boolean inCombat() { return phase == Phase.COMBAT && !resolving; }

    boolean beginPlanning(Runnable expireReturns) {
        if (resolving || (phase != Phase.NEW && phase != Phase.COMBAT)) return false;
        if (battleDecided()) return false;
        resolving = true;
        try {
            if (phase == Phase.COMBAT) {
                publish(Trigger.ON_TURN_END);
                expireReturns.run();
                if (battleDecided()) return false;
            }
            number++;
            phase = Phase.PLANNING;
            // Turn-start listeners and the following hand draw must see the same availability.
            battle.player.getCaster().onTurnStart(number);
            publish(Trigger.ON_TURN_START);
            return !battleDecided();
        } finally {
            resolving = false;
        }
    }

    void beginCombat() {
        if (resolving || phase != Phase.PLANNING) throw new IllegalStateException("No planning phase to close");
        resolving = true;
        try {
            phase = Phase.COMBAT;
            publish(Trigger.ON_COMBAT_PHASE_START);
            battleDecided();
        } finally {
            resolving = false;
        }
    }

    // Resolve the whole batch in stable order, even if an earlier listener deals lethal damage.
    private void publish(Trigger trigger) {
        List<Combatant> participants = new ArrayList<>();
        if (battle.player.isAlive()) participants.add(battle.player);
        for (var enemy : battle.enemies) if (enemy.isAlive()) participants.add(enemy);
        List<StatusContainer.TurnEnd> snapshots = new ArrayList<>();
        if (trigger == Trigger.ON_TURN_END) {
            for (var actor : participants) snapshots.add(actor.getStatusContainer().captureTurnEnd());
            snapshots.forEach(StatusContainer.TurnEnd::resolve);
        }
        for (var actor : participants) events.fire(new TriggerEvent(trigger, actor, number));
        snapshots.forEach(StatusContainer.TurnEnd::consumeDurations);
    }

    // Outcome presentation may wait for a death fade. A new hand must never wait on that fade.
    private boolean battleDecided() {
        if (battle.player.isAlive() && battle.enemies.stream().anyMatch(Combatant::isAlive)) return false;
        phase = Phase.FINISHED;
        return true;
    }
}
