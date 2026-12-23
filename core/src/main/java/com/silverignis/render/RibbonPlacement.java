package com.silverignis.render;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;

/** Local ribbon to strike plane coordinates. Signed span mirrors the sweep. */
public record RibbonPlacement(float x, float y, float span, float scale) {
    /** Resolve a cast once, including its emission plane before the first render. */
    @FunctionalInterface
    public interface Projection {
        RibbonPlacement place(Matrix4 plane, float startX, float endX, float z, float minY);
    }

    public float placeX(float local) { return x + span * local; }
    public float placeY(float local) { return y + scale * local; }

    public Vector2 sample(RibbonGeometry geometry, int lane, float u, Vector2 out) {
        var segment = geometry.segmentAt(lane, u);
        float t = (u - segment.u()) / segment.du();
        return out.set(placeX(segment.x() + segment.dx() * t), placeY(segment.y() + segment.dy() * t));
    }

    public Vector2 tangent(RibbonGeometry.Segment segment, Vector2 out) {
        return out.set(span * segment.dx(), scale * segment.dy()).nor();
    }

    public Vector2 normal(RibbonGeometry.Segment segment, Vector2 out) {
        return tangent(segment, out).rotate90(1);
    }
}
