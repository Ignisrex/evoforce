package com.silverignis.render;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static com.silverignis.render.GuardGeometry.STRIDE;

class GuardGeometryTest {
    private static Vector3 point(float[] data, int at) {
        return new Vector3(data[at], data[at+1], data[at+2]);
    }

    @Test void everyShardHasAreaAndRotatesAroundItsOwnCenter() {
        float[] data = GuardGeometry.vertices();
        assertEquals(GuardGeometry.COLUMNS * GuardGeometry.ROWS * 6 * STRIDE, data.length);
        for (int i = 0; i < data.length; i += 3 * STRIDE) {
            Vector3 a = point(data, i);
            Vector3 b = point(data, i + STRIDE);
            Vector3 c = point(data, i + 2 * STRIDE);
            Vector3 center = a.cpy().add(b).add(c).scl(1f / 3);
            assertTrue(b.sub(a).crs(c.sub(a)).len2() > .000001f);
            for (int k = 0; k < 3; k++) {
                assertTrue(center.epsilonEquals(point(data, i + k * STRIDE + 5), .00001f));
            }
        }
    }
}
