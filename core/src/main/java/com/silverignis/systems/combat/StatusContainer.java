package com.silverignis.systems.combat;

import com.silverignis.systems.combat.status.TurnStatus;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Owns attachment and removal. A consumed status leaves the live map immediately. */
public final class StatusContainer {
    private final Combatant owner;
    private final EnumMap<StatusType, Status> byType = new EnumMap<>(StatusType.class);
    private StatusContext context;

    public StatusContainer(Combatant owner) {
        this.owner = owner;
    }

    public Combatant getOwner() { return owner; }

    public void bind(StatusContext context) {
        if (context.owner() != owner) throw new IllegalArgumentException("Wrong status owner");
        if (!byType.isEmpty()) throw new IllegalStateException("Cannot rebind live statuses");
        this.context = context;
    }

    public Status apply(Status incoming) {
        if (context == null) throw new IllegalStateException("Bind status context before application");
        if (incoming.isExpired() || (owner != null && !owner.isAlive())) return incoming;
        if (incoming.attached()) throw new IllegalArgumentException("Status already attached");
        Status existing = byType.get(incoming.getType());
        if (existing != null) {
            if (existing.getClass() != incoming.getClass() || existing.lifetime() != incoming.lifetime())
                throw new IllegalArgumentException("Conflicting status lifetimes for " + incoming.getType());
            existing.mergeFrom(incoming);
            existing.afterApplication(this, context);
            return existing;
        }
        byType.put(incoming.getType(), incoming);
        try {
            incoming.attach(this, context);
            if (!incoming.isExpired()) incoming.afterApplication(this, context);
        } catch (RuntimeException failure) {
            if (byType.get(incoming.getType()) == incoming) remove(incoming.getType());
            throw failure;
        }
        return incoming;
    }

    public boolean has(StatusType type) { return byType.containsKey(type); }
    public Status get(StatusType type) { return byType.get(type); }

    public void remove(StatusType type) {
        Status removed = byType.remove(type);
        if (removed != null) removed.detach(context);
    }

    public void clear() {
        for (StatusType type : List.copyOf(byType.keySet())) remove(type);
    }

    public boolean blocksMovement() { return anyActive(Status::blocksMovement); }
    public boolean blocksAttack() { return anyActive(Status::blocksAttack); }
    public boolean blocksCasting() { return anyActive(Status::blocksCasting); }

    public float recoveryFactor() {
        float f = 1f;
        for (Status s : byType.values()) f *= s.recoveryFactor();
        return f;
    }

    private boolean anyActive(Predicate<Status> p) {
        for (Status s : byType.values()) if (p.test(s)) return true;
        return false;
    }

    /** First live status that consumes the attempt wins; the step then fails. */
    public boolean consumeMoveAttempt() {
        return anyActive(Status::consumesMoveAttempt);
    }

    public void tick() {
        // A tick can kill the owner or replace another status before its turn.
        if (byType.isEmpty()) return;
        for (Status status : List.copyOf(byType.values())) {
            if (!status.isExpired()) status.tick(context);
        }
    }

    /** Capture every owner before resolving any end effects. Consume durations after all reactions. */
    public TurnEnd captureTurnEnd() { return new TurnEnd(); }

    public final class TurnEnd {
        private record Charge(TurnStatus status, int revision) {}

        private final Set<StatusType> active = Set.copyOf(byType.keySet());
        private final List<Status> statuses = List.copyOf(byType.values());
        private final List<Charge> charges = new ArrayList<>();

        private TurnEnd() {
            for (Status status : statuses) {
                if (status instanceof TurnStatus timed) charges.add(new Charge(timed, timed.revision()));
            }
        }

        public void resolve() {
            for (Status status : statuses) {
                if (!status.isExpired()) status.onTurnEnd(context, active);
            }
        }

        public void consumeDurations() {
            for (Charge charge : charges) {
                TurnStatus status = charge.status();
                if (!status.isExpired() && status.revision() == charge.revision()) status.consumeTurn();
            }
        }
    }
}
