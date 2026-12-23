package com.silverignis.skills.visuals.beam;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.entities.Battlefield;
import com.silverignis.render.CombatSpace;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.VisualState;

/** Samples the active interval directly so seeking and hitstop never accumulate rotation. */
final class BeamMotion {
    final Matrix4 core = new Matrix4();
    final Matrix4 shell = new Matrix4();
    private final Vector3 origin = new Vector3();
    float tiles, opacity;

    boolean sample(VisualState state, float alpha, float radiusTiles, float coreRatio, float turns) {
        if (state.phase != Phase.ACTIVE || state.activeFrames <= 0) return false;
        int facing = state.dir;
        if ((state.farCol - state.nearCol) * facing < 0) return false;
        CombatSpace.castOrigin(state.nearCol - facing, state.row, facing, origin);
        float width = Battlefield.panelFloorWidth();
        float length = (Battlefield.floorX(state.farCol + .5f * facing) - origin.x) * facing;
        tiles = length / width;

        float frame = state.phaseProgress * state.activeFrames;
        float t = Math.clamp((frame - (1f - alpha)) / Math.max(1, state.activeFrames - 1), 0f, 1f);
        float collapse = Math.clamp((t - .9f) * 10f, 0f, 1f);
        float radius = width * radiusTiles * (.64f + .36f * Math.min(1f, t * 10f))
            * (1f - .95f * collapse);
        opacity = 1f - .86f * collapse * collapse;
        core.setToTranslation(origin);
        if (facing < 0) core.rotate(Vector3.Y, 180f);
        shell.set(core).rotate(Vector3.X, turns * 360f * rotation(t)).scale(length, radius, radius);
        core.scale(length, radius * coreRatio, radius * coreRatio);
        return true;
    }

    // Integral of speed ramping to full at 25%, cruising, then braking over the last 10%.
    static float rotation(float t) {
        float brake = Math.max(0, t - .9f);
        return (t < .25f ? 2f * t * t : t - .125f - 5f * brake * brake) / .825f;
    }
}
