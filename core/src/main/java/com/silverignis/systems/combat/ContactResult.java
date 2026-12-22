package com.silverignis.systems.combat;

/** Stop requested by this contact in fixed ticks, excluding unrelated controller holds. */
public record ContactResult(Outcome outcome, int casterStop, int targetStop) {
    public enum Outcome { HIT, BLOCK, PARRY, ABSORBED, NO_CONTACT }

    public static final ContactResult HIT = new ContactResult(Outcome.HIT, 0, 0);
    public static final ContactResult BLOCK = new ContactResult(Outcome.BLOCK, 0, 0);
    public static final ContactResult ABSORBED = new ContactResult(Outcome.ABSORBED, 0, 0);
    public static final ContactResult NONE = new ContactResult(Outcome.NO_CONTACT, 0, 0);

    public boolean landed() { return outcome == Outcome.HIT; }
}
