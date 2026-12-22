package com.silverignis.skills.visuals.strike;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.Vfx;
import com.silverignis.render.RenderContext;
import com.silverignis.skills.visuals.AbstractSkillVisual;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.Trigger;
import com.silverignis.skills.visuals.SkillVisuals;
import com.silverignis.skills.visuals.VisualState;

public final class FlameClawVisual extends AbstractSkillVisual {
    private static final float DURATION = 32f / 60f;
    private static final float CONTACT = 12f / 60f;
    private final Vector3 tip = new Vector3();
    private float startX, endX, z;
    private VisualState strike;
    private boolean connected;
    private float age = -1f;
    private float previousAge;

    @Override
    protected void react(Trigger trigger, VisualState state, ParticleEngine engine) {
        switch (trigger) {
            case WINDUP -> {
                strike = state;
                float step = state.dir * Battlefield.panelFloorWidth();
                startX = Battlefield.floorX(state.hitTiles.first()) - .48f * step;
                endX = Battlefield.floorX(state.hitTiles.peek());
                z = Battlefield.floorZ(state.row);
                tip.set(startX, 1.36f, z);
                play(engine, Vfx.clawWake(state.dir), track(tip));
            }
            case ACTIVE -> {
                stopEmitters();
                previousAge = age = CONTACT;
            }
            case STRIKE_HIT -> {
                connected = true;
                burst(engine, Vfx.clawContact(), state.impactPos);
            }
            default -> {}
        }
    }

    @Override
    public void update(float delta) {
        if (age < 0f) {
            if (strike != null && !hasEnded()) moveTip(strike.phaseProgress);
            return;
        }
        previousAge = age;
        if (!connected || hasEnded() || !strike.casterInHitstop) age += delta;
    }

    private void moveTip(float progress) {
        float angle = MathUtils.PI * progress;
        tip.set(MathUtils.lerp(startX, endX, MathUtils.sin(angle)),
            .58f + .78f * MathUtils.cos(angle), z);
    }

    @Override
    public void render(RenderContext rc, VisualState state) {
        if (age >= DURATION) return;
        if (age < 0f && (state.phase != Phase.WINDUP || hasEnded())) return;
        float time = age < 0f ? CONTACT * state.phaseProgress
            : MathUtils.lerp(previousAge, age, rc.alpha);
        float x = rc.project(startX, z).x;
        var end = rc.project(endX, z);
        float span = end.x - x;
        float scale = rc.depthScale(z);
        ClawFlames.draw(rc.batch, rc.skillShaders.clawPath(), SkillVisuals.assets.fireParticles().tongues(),
            x, end.y, span, scale, time / CONTACT, state.elapsed);
        rc.skillShaders.drawClaw(rc.batch, x, end.y, span, scale, time / DURATION);
    }

    @Override
    public boolean isDone() {
        return hasEnded() && (age < 0f || age >= DURATION);
    }
}
