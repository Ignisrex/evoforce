package com.silverignis.skills.visuals.beam;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.Anchor;
import com.silverignis.render.CombatSpace;
import java.util.Random;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.VisualState;

/** Samples the active interval directly so seeking and hitstop never accumulate drift. */
final class BeamMotion {
    final Matrix4 core = new Matrix4();
    final Matrix4 fins = new Matrix4();
    final Matrix4 streaks = new Matrix4();
    final Matrix4 orb = new Matrix4();
    final Matrix4 focus = new Matrix4();
    final Matrix4 gather = new Matrix4();
    final Vector3 origin = new Vector3();
    float tiles, opacity, flow, charge, age, ball;

    static Vector3 origin(VisualState state, Vector3 out) {
        return CombatSpace.beamOrigin(state.nearCol - state.dir, state.row, state.dir, out);
    }

    static float span(VisualState state, Vector3 start) {
        return Battlefield.floorX(state.farCol + .5f * state.dir) - start.x;
    }

    boolean sample(VisualState state, float alpha) {
        float width = Battlefield.panelFloorWidth();
        float progress = Math.clamp(state.phaseProgress, 0f, 1f);
        origin(state, origin);
        charge = state.phase == Phase.WINDUP ? progress : 0;
        age = -1;
        flow = 0;
        opacity = 0;
        tiles = 0;
        int facing = state.dir;
        ball = Interpolation.smooth.apply(Math.min(1,charge/.42f))
            * (1 - Interpolation.smooth.apply(Math.clamp((charge-.5f)/.18f,0,1)));
        float orbRadius = width * .117f * ball;
        orb.setToTranslation(origin).rotate(Vector3.Z, facing * charge * 110)
            .scale(orbRadius, orbRadius, orbRadius);
        float reach = width * (1 - .94f * Interpolation.smooth.apply(Math.min(1,charge/.63f)));
        gather.setToTranslation(origin).scale(facing * reach, reach * .84f, reach)
            .rotate(Vector3.X, 26 * charge);
        if ((state.farCol - state.nearCol) * facing < 0) return false;
        float length = span(state, origin) * facing;
        tiles = length / width;
        if (state.phase != Phase.ACTIVE || state.activeFrames <= 0) return false;

        float frame = state.phaseProgress * state.activeFrames;
        float t = Math.clamp((frame - (1f - alpha)) / Math.max(1, state.activeFrames - 1), 0f, 1f);
        age = t;
        float collapse = Math.clamp((t - .9f) * 10f, 0f, 1f);
        float radius = radialScale(t);
        opacity = 1f - .20f * collapse * collapse;
        core.setToTranslation(origin);
        if (facing < 0) core.rotate(Vector3.Y, 180f);
        flow = travel(t);
        charge = 1f - collapse;
        fins.set(core).rotate(Vector3.X, 220f * flow).scale(length, radius, radius);
        streaks.set(core).rotate(Vector3.X, 138f - 176f * flow).scale(.87f * length, radius, radius);
        core.scale(length, radius, radius);
        return true;
    }

    private static float radialScale(float t) {
        float collapse = Math.clamp((t - .9f) * 10f, 0f, 1f);
        return Battlefield.panelFloorWidth() * .51f * (.29f + .71f * Math.min(1f, t * 13f))
            * (1f - .95f * collapse);
    }

    /** Sample the Lance profile from export_ice_beam.py at birth, independent of render rate. */
    static Anchor edge(VisualState state, int side) {
        Vector3 start = origin(state, new Vector3());
        float length = span(state, start);
        return new Anchor() {
            @Override public void point(Vector3 out) { out.set(start); }

            @Override public void scatter(Vector3 out, Random random) {
                float u = .09f + .81f * random.nextFloat();
                float throat = Math.min(1, u/.22f);
                float mid = MathUtils.sin(MathUtils.PI * u);
                float radius = .012f + .47f * (float) Math.sqrt(throat*(2-throat)) - .055f*mid*mid;
                float t = Math.min(1, state.phaseProgress * state.activeFrames / Math.max(1, state.activeFrames-1));
                float angle = .64f + (random.nextFloat()-.5f)*.58f;
                float r = radius * radialScale(t);
                out.add(u * length, side * r * MathUtils.cos(angle), -side * r * MathUtils.sin(angle));
            }
        };
    }

    // Integral of speed ramping to full at 25%, cruising, then braking over the last 10%.
    static float travel(float t) {
        float brake = Math.max(0, t - .9f);
        return (t < .25f ? 2f * t * t : t - .125f - 5f * brake * brake) / .825f;
    }
}
