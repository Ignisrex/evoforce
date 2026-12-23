package com.silverignis.render;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.math.MathUtils;
import com.silverignis.entities.Battlefield;

/** Shared curved glass. Triangle-local coordinates and pivots let the same mesh shatter. */
public final class GuardGeometry {
    public static final float RADIUS_COLS = .53f;
    private static final float LIFT = .10f, HEIGHT = .74f;
    public static final float CENTER_HEIGHT = (LIFT + HEIGHT * .5f) * Battlefield.panelFloorWidth();

    private GuardGeometry() {}

    static final int COLUMNS = 12, ROWS = 4, STRIDE = 10;

    static Mesh create() {
        float[] data = vertices();
        return new Mesh(true, data.length / STRIDE, 0, VertexAttribute.Position(),
            VertexAttribute.TexCoords(0), new VertexAttribute(Usage.Generic, 3, "a_pivot"),
            VertexAttribute.TexCoords(1)).setVertices(data);
    }

    static float[] vertices() {
        float[] data = new float[COLUMNS * ROWS * 6 * STRIDE];
        int offset = 0;
        for (int x = 0; x < COLUMNS; x++) {
            for (int y = 0; y < ROWS; y++) {
                int first = (x + y) % 2;
                for (int half = 0; half < 2; half++) {
                    int start = offset;
                    for (int k = 0; k < 3; k++) {
                        int corner = (first + half * 2 + k) % 4;
                        int i = x + (corner == 1 || corner == 2 ? 1 : 0);
                        int h = y + (corner >= 2 ? 1 : 0);
                        float jitter = MathUtils.sin(i * 36.7f + h * 13.2f);
                        float u = (i + (i % COLUMNS == 0 ? 0 : .23f * jitter)) / COLUMNS;
                        float v = (h + (h % ROWS == 0 ? 0 : .22f * jitter)) / ROWS;
                        float angle = (u - .5f) * 144 * MathUtils.degreesToRadians;
                        float bow = 1f - .09f * (2*v-1) * (2*v-1);
                        data[offset] = Battlefield.panelFloorWidth() * RADIUS_COLS * bow * MathUtils.cos(angle);
                        data[offset+1] = Battlefield.panelFloorWidth() * (LIFT + HEIGHT * v);
                        data[offset+2] = -Battlefield.panelFloorDepth() * .48f * MathUtils.sin(angle);
                        data[offset+3] = u;
                        data[offset+4] = v;
                        data[offset+8] = k == 0 ? 1 : 0;
                        data[offset+9] = k == 1 ? 1 : 0;
                        offset += STRIDE;
                    }
                    for (int axis = 0; axis < 3; axis++) {
                        int a = start + axis;
                        float center = (data[a] + data[a+STRIDE] + data[a+2*STRIDE]) / 3;
                        for (int k = 0; k < 3; k++) data[a + k*STRIDE + 5] = center;
                    }
                }
            }
        }
        return data;
    }
}
