package com.silverignis.particles;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.systems.combat.Combatant;

import java.util.Random;

@FunctionalInterface
public interface Anchor {

    void point(Vector3 out);

    /** Per-particle variation is separate from the stable point used for motion and depth. */
    default void scatter(Vector3 out, Random random) {}

    static Anchor at(float x, float y, float z) { return out -> out.set(x, y, z); }
    static Anchor follow(Combatant c) { return c::worldPos; }

    /** Uniform random point inside an axis-aligned box (center ± half-extents). */
    static Anchor region(float cx, float cy, float cz, float hx, float hy, float hz) {
        return new Anchor() {
            @Override public void point(Vector3 out) { out.set(cx, cy, cz); }
            @Override public void scatter(Vector3 out, Random random) {
                out.add((2 * random.nextFloat() - 1) * hx, (2 * random.nextFloat() - 1) * hy,
                    (2 * random.nextFloat() - 1) * hz);
            }
        };
    }

    /** Spiral from a circle to a rectangle, then trace the border after settle. */
    static Anchor spiralIn(float cx, float cy, float cz, float startRadius, float endHx,
                           float endHz, float revolutions, float phaseDeg, float settle) {
        return EmissionPath.burst((t, out) -> {
            float ang = phaseDeg * MathUtils.degRad + t * revolutions * MathUtils.PI2;
            float cos = MathUtils.cos(ang), sin = MathUtils.sin(ang);
            float end = Math.min(endHx / Math.max(Math.abs(cos), 1e-4f),
                                 endHz / Math.max(Math.abs(sin), 1e-4f));
            float rt = Math.min(t / settle, 1f);
            float r = end + (startRadius - end) * (1f - rt);
            out.set(cx + cos * r, cy, cz + sin * r);
        });
    }

    /** Random point on the edge of an x/z rectangle. */
    static Anchor rim(float cx, float cy, float cz, float hx, float hz) {
        return new Anchor() {
            @Override public void point(Vector3 out) { out.set(cx, cy, cz); }
            @Override public void scatter(Vector3 out, Random random) {
                boolean horizontal = random.nextBoolean();
                float edge = random.nextBoolean() ? 1 : -1;
                float along = 2 * random.nextFloat() - 1;
                out.add((horizontal ? along : edge) * hx, 0, (horizontal ? edge : along) * hz);
            }
        };
    }
}
