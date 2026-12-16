package com.silverignis.systems.staging;

import com.silverignis.components.Caster;
import com.silverignis.components.ManaPool;
import com.silverignis.skills.Skill;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.skills.slots.ButtonSlot;
import com.silverignis.skills.slots.SkillSlots;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.systems.SkillVars;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.staging.StagingRules.Failure;
import com.silverignis.systems.staging.StagingRules.Preview;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/** One visit to the paused menu. Only commit writes the draft into the caster. */
public final class StagingSession {
    private static final int HAND_SIZE = 6;
    private record Pick(SlotKey slot, Skill skill, Preview price) {}
    public enum State { OPEN, COMMITTED, CANCELLED }

    private final Caster caster;
    private final ManaPool mana;
    private final int initialChill;
    private final float budget;
    private final Combatant player;
    private final SkillSlots draft = new SkillSlots();
    private final List<Skill> hand;
    private final List<Skill> handView;
    private final Deque<Pick> history = new ArrayDeque<>();
    private final List<Preview> prices = new ArrayList<>();
    private int pendingCost;
    private int reservedChill;
    private State state = State.OPEN;

    public static StagingSession open(Combatant player, ManaPool mana, SkillVars vars) {
        // Expiry is permanent even if the player later leaves without committing.
        Keywords.expireBargains(vars, player);
        return new StagingSession(player, mana);
    }

    private StagingSession(Combatant player, ManaPool mana) {
        this.player = player;
        caster = player.getCaster();
        this.mana = mana;
        budget = mana.getCurrent();
        initialChill = Keywords.chillStacks(player);
        draft.setSlotCapacity(caster.getSlots().getSlotCapacity());
        copySlots(caster.getSlots(), draft);
        hand = new ArrayList<>(caster.getDeck().drawHand(HAND_SIZE, draft, caster::isLoaded));
        handView = Collections.unmodifiableList(hand);
        repriceHand();
    }

    private static void copySlots(SkillSlots source, SkillSlots destination) {
        destination.clearAll();
        for (SlotKey key : SlotKey.values()) {
            source.get(key).forEach(destination.get(key)::add);
        }
    }

    public State state() { return state; }
    public List<Skill> hand() { return handView; }
    public List<Skill> stack(SlotKey key) { return draft.get(key).view(); }
    public int used() { return draft.getSlotsUsed(); }
    public int capacity() { return draft.getSlotCapacity(); }
    public int pendingCost() { return pendingCost; }
    public int reservedChill() { return reservedChill; }
    public int maxMana() { return mana.getMax(); }
    public float available() { return Math.max(0f, budget - pendingCost); }
    public float projectedDebt() { return Math.max(0f, pendingCost - budget); }

    private int revision;

    /** Changes once per successful draft edit, including edits that leave the total cost unchanged. */
    public int revision() { return revision; }

    private void repriceHand() {
        revision++;
        prices.clear();
        boolean full = draft.isFull();
        for (Skill skill : hand) {
            prices.add(StagingRules.preview(skill, caster.getSlots().contains(skill),
                initialChill - reservedChill, budget - pendingCost, full));
        }
    }

    public Preview preview(int index) {
        if (state != State.OPEN) return rejected(Failure.CLOSED);
        if (hand.isEmpty()) return rejected(Failure.EMPTY_HAND);
        if (index < 0 || index >= hand.size()) return rejected(Failure.INVALID_SELECTION);
        return prices.get(index);
    }

    private Preview rejected(Failure failure) {
        return new Preview(0, 0, false, projectedDebt(), failure);
    }

    public Failure assign(int index, SlotKey key) {
        Preview price = preview(index);
        if (!price.allowed()) return price.failure();
        if (key == null) return Failure.INVALID_SELECTION;
        Skill skill = hand.remove(index);
        draft.get(key).add(skill);
        history.push(new Pick(key, skill, price));
        pendingCost += price.cost();
        reservedChill += price.chillUsed();
        repriceHand();
        return Failure.NONE;
    }

    public boolean canUndoLast() { return state == State.OPEN && !history.isEmpty(); }

    public boolean undoLast() {
        return !history.isEmpty() && undoSlot(history.peek().slot());
    }

    public boolean undoSlot(SlotKey key) {
        if (state != State.OPEN) return false;
        ButtonSlot slot = draft.get(key);
        Skill skill = slot.removeLast();
        if (skill == null) return false;
        // New picks are appended after prepaid cards. The first history match is the tail.
        var it = history.iterator();
        while (it.hasNext()) {
            Pick pick = it.next();
            if (pick.slot() != key) continue;
            assert pick.skill() == skill;
            it.remove();
            pendingCost -= pick.price().cost();
            reservedChill -= pick.price().chillUsed();
            break;
        }
        hand.add(skill);
        repriceHand();
        return true;
    }

    public boolean commit() {
        if (state != State.OPEN) return false;
        state = State.COMMITTED;
        copySlots(draft, caster.getSlots());
        Keywords.consumeChill(player, reservedChill);
        mana.commitStaged(pendingCost);
        caster.tickDeck(1f);
        return true;
    }

    public boolean cancel() {
        if (state != State.OPEN) return false;
        state = State.CANCELLED;
        mana.drainAll();
        caster.tickDeck(1f);
        return true;
    }
}
