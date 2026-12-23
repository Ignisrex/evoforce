package com.silverignis.particles;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

import java.util.Comparator;

/** Reusable, camera-sorted world quads. Never retain a particle from the simulation pool. */
final class ParticleFrame {
    static final class Quad {
        final Vector3 center = new Vector3();
        final Vector3 right = new Vector3();
        final Vector3 up = new Vector3();
        TextureRegion region;
        boolean additive;
        float depth, color;

        int write(float[] vertices, int i) {
            i = corner(vertices, i, -1, -1, region.getU(), region.getV2());
            i = corner(vertices, i,  1, -1, region.getU2(), region.getV2());
            i = corner(vertices, i,  1,  1, region.getU2(), region.getV());
            return corner(vertices, i, -1, 1, region.getU(), region.getV());
        }

        private int corner(float[] vertices, int i, int x, int y, float u, float v) {
            vertices[i++] = center.x + x * right.x + y * up.x;
            vertices[i++] = center.y + x * right.y + y * up.y;
            vertices[i++] = center.z + x * right.z + y * up.z;
            vertices[i++] = color;
            vertices[i++] = u;
            vertices[i++] = v;
            return i;
        }
    }

    private static final Comparator<Quad> FAR_FIRST = (a, b) -> Float.compare(b.depth, a.depth);
    private final Array<Quad> pool = new Array<>();
    private final Array<Quad> sorted = new Array<>();
    private final Vector3 forward = new Vector3(), right = new Vector3(), up = new Vector3();
    private final Vector3 axisX = new Vector3(), axisY = new Vector3();
    private final Vector3 eye = new Vector3(), ray = new Vector3();
    private final Color tint = new Color();

    int size() { return sorted.size; }
    Quad get(int i) { return sorted.get(i); }

    void collect(ParticleEngine engine, Vector3 position, Vector3 direction, Vector3 cameraUp) {
        for (int i = 0; i < sorted.size; i++) sorted.get(i).region = null;
        sorted.clear();
        if (engine == null) return;
        eye.set(position);
        forward.set(direction);
        right.set(forward).crs(cameraUp).nor();
        up.set(right).crs(forward).nor();
        var emitters = engine.emitters();
        for (int i = 0; i < emitters.size; i++) emitters.get(i).collect(this);
        if (sorted.size > 1) sorted.sort(FAR_FIRST);
    }

    void add(Particle p, EmitterSpec spec, Vector3 base) {
        float t = p.age / p.life;
        float half = .5f * p.size(t);
        p.tint(spec, t, tint);
        if (half <= 0f || tint.a <= 0f) return;
        if (pool.size == sorted.size) pool.add(new Quad());
        Quad q = pool.get(sorted.size);
        sorted.add(q);
        q.center.set(base).add(p.pos);
        q.depth = forward.dot(q.center);
        q.region = spec.frame(p.texIndex, t);
        q.color = tint.toFloatBits();
        q.additive = spec.additive;

        axisX.set(right);
        axisY.set(up);
        float angle = p.rot;
        switch (spec.facing) {
            case WORLD_XY -> { axisX.set(Vector3.X); axisY.set(Vector3.Y); }
            case WORLD_XZ -> { axisX.set(Vector3.X); axisY.set(0, 0, -1); }
            case VELOCITY -> {
                // Remove radial motion before measuring the perspective screen tangent.
                ray.set(q.center).sub(eye);
                float distance = ray.dot(forward);
                float radial = distance > .00001f ? p.vel.dot(forward) / distance : 0f;
                float x = p.vel.dot(right) - radial * ray.dot(right);
                float y = p.vel.dot(up) - radial * ray.dot(up);
                angle = x * x + y * y < .000001f ? 0f : MathUtils.atan2Deg(y, x);
            }
            case CAMERA -> { }
        }
        float cos = MathUtils.cosDeg(angle), sin = MathUtils.sinDeg(angle);
        float width = spec.stretch > 0 ? half * (1f + spec.stretch * p.vel.len()) : half;
        q.right.set(axisX).scl(cos).mulAdd(axisY, sin).scl(width);
        q.up.set(axisY).scl(cos).mulAdd(axisX, -sin).scl(half);
    }
}
