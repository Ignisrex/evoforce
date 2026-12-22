package com.silverignis.skills.visuals;

import com.silverignis.systems.combat.ContactResult;

/** One synchronous notification. Only the optional tracking handle reads live state. */
public sealed interface VisualEvent {
    enum Lifecycle implements VisualEvent { CAST, INTERRUPTED, END }
    record Enter(Phase phase) implements VisualEvent {}
    record Point(float x, float y, float z) {}
    record Impact(Point point) implements VisualEvent {}
    record Clash(Point point) implements VisualEvent {}
    record Pulse(int index) implements VisualEvent {}

    @FunctionalInterface
    interface Tracking {
        /** Returns null when the target is lost. */
        Point position();
    }

    record Contact(Point point, ContactResult result, Tracking tracking) implements VisualEvent {}
}
