package com.silverignis.ui.battle;

/** One target and one kind of HP change. All timings are combat ticks. */
final class CombatNumber {
    static final int HOLD = 21;
    static final int FADE = 15;
    private int total;
    private int remaining;
    private boolean linked;
    private boolean updated;
    int age;
    int sinceHit;
    String text;

    void add(int amount, boolean continuing, boolean healing) {
        if (amount <= 0) return;
        // Damage arrives before registerHit. Preserve simultaneous hits even on
        // the opening tick, but never carry an expired combo into the next one.
        if (!updated && !(linked && continuing)) {
            total = 0;
            age = 0;
        }
        total += amount;
        text = (healing ? "+" : "") + total;
        sinceHit = 0;
        remaining = HOLD + FADE;
        updated = true;
    }

    void finishTick(boolean comboActive) {
        if (remaining == 0) return;
        if (updated) {
            linked = comboActive;
            updated = false;
        } else {
            age++;
            sinceHit++;
            if (linked && !comboActive) linked = false;
            else if (!linked) remaining--;
        }
    }

    float damageScale() {
        // Keep ordinary hits compact and cap the size of long combos.
        return .74f + .36f * Math.min(total / 120f, 1f);
    }

    float alpha() {
        return Math.min(1f, remaining / (float) FADE);
    }
}
