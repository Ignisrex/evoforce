package com.silverignis.skills.slots;

import com.silverignis.skills.Skill;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A single button's queue. FIFO: the first skill staged sits on top and
 * fires first; later picks line up underneath. Unbounded — the shared
 * pool limit lives on {@link SkillSlots}.
 */
public class ButtonSlot {

    private List<Skill> snapshot;
    private final SlotKey key;
    private final Deque<Skill> stack = new ArrayDeque<>();

    public ButtonSlot(SlotKey key) {
        this.key = key;
    }

    public SlotKey getKey()     { return key; }
    public boolean isEmpty()    { return stack.isEmpty(); }
    public int     size()       { return stack.size(); }

    /** Next to fire, without consuming. */
    public Skill peek() {
        return stack.peekFirst();
    }

    /** Take the next to fire. Returns {@code null} if empty. */
    public Skill pop() {
        snapshot = null;
        return stack.pollFirst();
    }

    /** Queue under everything already staged. */
    public boolean add(Skill skill) {
        snapshot = null;
        stack.addLast(skill);
        return true;
    }

    /** Take back the most recently staged skill. Returns {@code null} if empty. */
    public Skill removeLast() {
        snapshot = null;
        return stack.pollLast();
    }

    public void clear() {
        snapshot = null;
        stack.clear();
    }

    /** Read-only snapshot for HUD rendering. */
    public List<Skill> view() {
        if (snapshot == null) snapshot = List.copyOf(stack);
        return snapshot;
    }

    public void removeIf(Predicate<Skill> test) {
        if (stack.removeIf(test)) snapshot = null;
    }

    public void forEach(Consumer<Skill> action) { stack.forEach(action);}
}
