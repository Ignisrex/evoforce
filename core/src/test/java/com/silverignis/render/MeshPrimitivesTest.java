package com.silverignis.render;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MeshPrimitivesTest {
    @Test void cylinderHasContinuousSeamAndOutwardWinding() {
        int sides = 24;
        var data = MeshPrimitives.cylinderData(sides);
        float[] v = data.vertices();
        short[] indices = data.indices();
        assertEquals((sides + 1) * 16, v.length);
        assertEquals(6 * sides, indices.length);
        for (int i = 0; i < v.length; i += 8) {
            assertEquals((i / 8) % 2, v[i]);
            assertEquals(v[i], v[i + 6]);
            assertEquals((i / 16) / (float) sides, v[i + 7]);
            var normal = new Vector3(v[i + 3], v[i + 4], v[i + 5]);
            assertEquals(1f, normal.len(), .00001f);
            assertEquals(new Vector3(0, v[i + 1], v[i + 2]), normal);
        }
        for (int i = 0; i < 16; i++) {
            if (i % 8 != 7) assertEquals(v[i], v[sides * 16 + i]);
        }
        for (int i = 0; i < indices.length; i += 3) {
            var a = vertex(v, indices[i]);
            var b = vertex(v, indices[i + 1]);
            var c = vertex(v, indices[i + 2]);
            assertTrue(b.sub(a).crs(c.sub(a)).dot(a) > 0);
        }
    }

    private static Vector3 vertex(float[] vertices, short index) {
        int i = Short.toUnsignedInt(index) * 8;
        return new Vector3(vertices[i], vertices[i + 1], vertices[i + 2]);
    }

    @Test void boundsRespectUnsignedShortIndices() {
        assertThrows(IllegalArgumentException.class, () -> MeshPrimitives.cylinderData(2));
        assertThrows(IllegalArgumentException.class, () -> MeshPrimitives.cylinderData(32768));
        short[] indices = MeshPrimitives.cylinderData(32767).indices();
        assertEquals(65535, Short.toUnsignedInt(indices[indices.length - 1]));
    }

    @Test void depthWritesRequireDepthTesting() {
        assertThrows(IllegalArgumentException.class, () ->
            new MeshState(MeshState.Blend.OPAQUE, false, true, MeshState.Cull.BACK));
    }
}
