package com.silverignis.particles;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

import java.util.function.DoubleSupplier;

/** A world-space curve. Each emitter keeps its own cursor, even when layers share a path. */
public final class EmissionPath implements Anchor {
    @FunctionalInterface
    public interface Curve {
        void sample(float u, Vector3 out);
    }

    private final Curve curve;
    private final DoubleSupplier progress;

    private EmissionPath(Curve curve, DoubleSupplier progress) {
        this.curve = curve;
        this.progress = progress;
    }

    /** Follow an external timeline. Emit only while moving and release at progress one. */
    public static EmissionPath sweep(Curve curve, DoubleSupplier progress) {
        return new EmissionPath(curve, java.util.Objects.requireNonNull(progress));
    }

    /** Distribute the whole burst over the curve in spawn order. */
    public static EmissionPath burst(Curve curve) { return new EmissionPath(curve, null); }

    boolean isBurst() { return progress == null; }

    float progress() {
        return isBurst() ? 0f : MathUtils.clamp((float) progress.getAsDouble(), 0f, 1f);
    }

    void sample(float u, Vector3 out) { curve.sample(u, out); }

    @Override public void point(Vector3 out) { sample(progress(), out); }
}
