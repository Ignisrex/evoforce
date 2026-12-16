package com.silverignis.ui.staging;

/** Interpolate both ends of the cost band together. Numbers always use the actual draft. */
final class ManaMotion {
    private float from, fromAfter, target, targetAfter, progress = 1f;
    private float duration;

    void target(float balance, float after, boolean snap) {
        if (!snap && balance == target && after == targetAfter) return;
        from = available();
        fromAfter = after();
        duration = balance == target ? 0.085f : 0.18f;
        target = balance;
        targetAfter = after;
        progress = snap ? 1f : 0f;
    }

    boolean advance(float delta) {
        if (progress >= 1f) return false;
        progress = Math.min(1f, progress + delta / duration);
        return true;
    }

    float available() { return interpolate(from, target); }
    float after() { return interpolate(fromAfter, targetAfter); }

    private float interpolate(float start, float end) {
        float remaining = 1 - progress;
        return end + (start - end) * remaining * remaining;
    }
}
