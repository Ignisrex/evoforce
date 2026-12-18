package com.silverignis.systems.combat.status.visuals;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.particles.Anchor;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.Vfx;

/** Amber pulse and sparks persist only while control is lost. */
final class StunVisual extends AbstractStatusVisual {

    private static final Color YELLOW   = new Color(1f, 0.95f, 0.3f, 1f);
    private static final float PULSE_HZ = 2.5f;

    private float t;

    @Override public void begin(Combatant owner, ParticleEngine particles) {
        play(particles, Vfx.stunStatic(), Anchor.follow(owner));
    }

    @Override public void update(float delta, Combatant owner) { t += delta; }

    @Override public void tint(Color inOut) {
        float k = 0.28f + 0.25f * (0.5f + 0.5f * MathUtils.sin(t * PULSE_HZ * MathUtils.PI2));
        blend(inOut, YELLOW, k);
    }
}
