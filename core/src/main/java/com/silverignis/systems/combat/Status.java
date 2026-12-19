package com.silverignis.systems.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public abstract class Status {
    public enum Lifetime { TIMED, STACKS, TURNS, PERSISTENT }

    protected final StatusType type;
    private StatusContainer container;
    private boolean expired;
    private List<TriggerBus.Subscription> subscriptions;

    protected Status(StatusType type) {
        this.type = type;
    }

    public final StatusType getType() { return type; }
    public final boolean isExpired() { return expired; }
    public Lifetime lifetime() { return Lifetime.PERSISTENT; }
    public float getRemaining() { return 0f; }
    public int stacks() { return 0; }

    final boolean attached() { return container != null; }

    final void attach(StatusContainer owner, StatusContext ctx) {
        container = owner;
        onApply(ctx);
    }

    protected final void expire() {
        if (container != null) container.remove(type);
        else expired = true;
    }

    final void detach(StatusContext ctx) {
        expired = true;
        container = null;
        if (subscriptions != null) {
            for (var subscription : subscriptions) subscription.unsubscribe();
            subscriptions.clear();
        }
        onRemove(ctx);
    }

    protected final void listen(StatusContext ctx, Trigger trigger, TriggerListener listener) {
        if (subscriptions == null) subscriptions = new ArrayList<>();
        subscriptions.add(ctx.triggers().subscribe(trigger, ctx.owner(), event -> {
            // The bus may already have snapshotted a listener removed earlier in this dispatch.
            if (!expired) listener.onTrigger(event);
        }));
    }

    /** Called once for subscriptions. */
    protected void onApply(StatusContext ctx) {}
    /** Evaluate thresholds after both initial application and subsequent merges. */
    protected void afterApplication(StatusContainer statuses, StatusContext ctx) {}
    protected void onRemove(StatusContext ctx) {}
    public void mergeFrom(Status incoming) {}
    public void tick(StatusContext ctx) {}
    protected void onTurnEnd(StatusContext ctx, Set<StatusType> activeAtEnd) {}

    /** Scales the owner's resource recovery — mana regen for the player,
     *  cooldown recovery for enemies. 1 = unaffected. */
    public float recoveryFactor() { return 1f; }

    public boolean blocksMovement(){ return false; }
    public boolean blocksAttack(){ return false; }
    public boolean blocksCasting(){ return false; }

    /** Consume the owner's voluntary move attempt (the attempt fails). Return
     *  true to consume; the status decides its own cost (e.g. self-expire). */
    public boolean consumesMoveAttempt(){ return false; }
}
