package com.silverignis.environment;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

import java.util.Arrays;

/** Top-down water depth and distance to the rock/water intersection, in world units. */
final class PoolBasin implements SceneTriangles {
    static final int SIZE = 256;
    final float[] depth = new float[SIZE * SIZE];
    final float[] shore = new float[SIZE * SIZE];
    final float left, back, span;
    private final float level;
    private final float step;

    PoolBasin(BoundingBox bounds) {
        level = bounds.max.y;
        span = Math.max(bounds.getWidth(), bounds.getDepth()) + .2f;
        left = bounds.getCenterX() - span / 2;
        back = bounds.getCenterZ() - span / 2;
        step = span / SIZE;
        Arrays.fill(depth, 1f);
        Arrays.fill(shore, 1f);
    }

    private int index(float offset) {
        return Math.max(0, Math.min(SIZE - 1, (int)(offset / step)));
    }

    @Override
    public void accept(Vector3 a, Vector3 b, Vector3 c) {
        if (Math.min(a.y, Math.min(b.y, c.y)) > level) return;
        float bx = b.x - a.x, bz = b.z - a.z, cx = c.x - a.x, cz = c.z - a.z;
        float det = bx * cz - bz * cx;
        if (Math.abs(det) > .000001f) {
            int x0 = index(Math.min(a.x, Math.min(b.x, c.x)) - left);
            int x1 = index(Math.max(a.x, Math.max(b.x, c.x)) - left);
            int z0 = index(Math.min(a.z, Math.min(b.z, c.z)) - back);
            int z1 = index(Math.max(a.z, Math.max(b.z, c.z)) - back);
            for (int j = z0; j <= z1; j++) {
                float z = back + (j + .5f) * step - a.z;
                for (int i = x0; i <= x1; i++) {
                    float x = left + (i + .5f) * step - a.x;
                    float u = (x * cz - z * cx) / det, v = (z * bx - x * bz) / det;
                    if (u < -.00001f || v < -.00001f || u + v > 1.00001f) continue;
                    float y = a.y + u * (b.y - a.y) + v * (c.y - a.y);
                    int at = j * SIZE + i;
                    depth[at] = Math.min(depth[at], Math.max(0, level - y));
                }
            }
        }
        // Vertical walls also produce a shoreline even with zero projected area.
        if ((a.y > level) != (b.y > level)) {
            Vector3 opposite = (c.y > level) == (a.y > level) ? b : a;
            segment(intersect(a, b), intersect(c, opposite));
        } else if ((a.y > level) != (c.y > level)) {
            segment(intersect(a, c), intersect(b, c));
        }
    }

    private Vector3 intersect(Vector3 a, Vector3 b) {
        return a.cpy().lerp(b, (level - a.y) / (b.y - a.y));
    }

    private void segment(Vector3 a, Vector3 b) {
        float dx = b.x - a.x, dz = b.z - a.z;
        float length2 = Math.max(.000001f, dx * dx + dz * dz);
        int x0 = index(Math.min(a.x, b.x) - left - 1);
        int x1 = index(Math.max(a.x, b.x) - left + 1);
        int z0 = index(Math.min(a.z, b.z) - back - 1);
        int z1 = index(Math.max(a.z, b.z) - back + 1);
        for (int j = z0; j <= z1; j++) {
            for (int i = x0; i <= x1; i++) {
                float x = left + (i + .5f) * step - a.x;
                float z = back + (j + .5f) * step - a.z;
                float t = Math.max(0, Math.min(1, (x * dx + z * dz) / length2));
                x -= t * dx;
                z -= t * dz;
                int at = j * SIZE + i;
                shore[at] = Math.min(shore[at], (float)Math.sqrt(x * x + z * z));
            }
        }
    }
}
