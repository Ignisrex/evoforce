package com.silverignis.entities;

import com.silverignis.components.ManaPool;

/** Visual clock for the player's full-mana silhouette, independent of animation frames. */
final class ManaPulse {
    private static final float PERIOD = 2f;
    private float age;
    private float strength;

    void update(ManaPool mana, float delta) {
        if (mana.getDebt() > 0f || mana.getCurrent() < mana.getMax()) {
            age = strength = 0f;
            return;
        }
        age = (age + delta) % PERIOD;
        strength = 0.18f + 0.82f * beat(age, 0.22f) + 0.50f * beat(age, 0.63f);
    }

    private static float beat(float time, float peak) {
        float x = Math.max(0f, 1f - Math.abs(time - peak) / 0.22f);
        return x * x * (3f - 2f * x);
    }

    float strength() { return strength; }
}
