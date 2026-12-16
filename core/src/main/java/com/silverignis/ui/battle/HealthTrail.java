package com.silverignis.ui.battle;

/** Visual history only. A heal cancels the old loss, even during a multi-hit trail. */
final class HealthTrail {
    static final float DELAY = 0.18f;
    static final float DURATION = 0.30f;
    private float start;
    private float target;
    private float elapsed;

    void reset(float ratio) {
        start = target = ratio;
        elapsed = 0;
    }

    void damage(float ratio) {
        start = ratio();
        target = ratio;
        elapsed = 0;
    }

    void advance(float delta) {
        elapsed += delta;
    }

    float ratio() {
        float progress = Math.clamp((elapsed - DELAY) / DURATION, 0f, 1f);
        return start + (target - start) * progress;
    }
}
