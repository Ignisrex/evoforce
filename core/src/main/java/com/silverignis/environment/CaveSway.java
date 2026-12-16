package com.silverignis.environment;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

/** Shear along world X in proportion to height above the plant's local ground plane. */
final class CaveSway {
    static final float PERIOD = 8f;
    private final Matrix4 target;
    private final Matrix4 rest;
    private final float amplitude;
    private final float lag;

    CaveSway(Matrix4 target, float amplitude, float lag) {
        this.target = target;
        this.rest = new Matrix4(target);
        this.amplitude = amplitude;
        this.lag = lag;
    }

    void apply(float seconds) {
        float phase = seconds * MathUtils.PI2 / PERIOD - lag;
        float bend = amplitude * (.72f * MathUtils.sin(phase * 2) + .28f * MathUtils.sin(phase * 3));
        target.idt().val[Matrix4.M01] = bend;
        target.mul(rest);
        target.val[Matrix4.M03] = rest.val[Matrix4.M03];
    }
}
