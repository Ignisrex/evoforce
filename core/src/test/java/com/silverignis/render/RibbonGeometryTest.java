package com.silverignis.render;

import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RibbonGeometryTest {
    @Test void separatesLaneFromUvWithoutChangingTheBatchDiagonal() {
        float[] source = {
            0, 0, 0, 4,  1, 0, 1, 4,  1, 1, 1, 5,  0, 1, 0, 5,
            0, 0, 0, 0,  1, 0, 1, 0,  1, 1, 1, 1,  0, 1, 0, 1
        };
        var geometry = RibbonGeometry.fromQuads(source);
        assertArrayEquals(new short[]{0,1,2,2,3,0, 4,5,6,6,7,4}, geometry.indices());
        for (int i = 0; i < 8; i++) {
            float[] vertices = geometry.vertices();
            for (int j = 0; j < 3; j++) assertEquals(source[i*4+j], vertices[i*5+j]);
            assertEquals(i < 4 ? 2f : 0f, vertices[i*5+4]);
            assertEquals(source[i*4+3], vertices[i*5+3] + 2 * vertices[i*5+4]);
        }
    }

    @Test void samplesAuthoredCentersByLaneAndUAcrossIndependentCasts() {
        var geometry = RibbonGeometry.fromQuads(new float[]{
            0,0,0,2,  1,2,.25f,2,  1,4,.25f,3,  0,2,0,3,
            0,0,0,0,  1,0,1,0,     1,2,1,1,     0,2,0,1,
            1,2,.25f,2,  3,2,1,2,  3,4,1,3,    1,4,.25f,3
        });
        var right = new RibbonPlacement(10, 4, 2, 3);
        var left = new RibbonPlacement(10, 4, -2, 3);
        Vector2 out = new Vector2();
        assertEquals(new RibbonGeometry.Bounds(0, 0, 3, 4), geometry.bounds());
        assertEquals(new Vector2(10, 7), right.sample(geometry, 1, 0, out));
        assertEquals(new Vector2(6, 13), left.sample(geometry, 1, .625f, out));
        assertEquals(new Vector2(14, 13), right.sample(geometry, 1, .625f, out));
        assertEquals(new Vector2(16, 13), right.sample(geometry, 1, 1, out));
        assertEquals(new Vector2(12, 7), right.sample(geometry, 0, 1, out));
        var segment = geometry.segmentAt(1, .5f);
        assertTrue(left.tangent(segment, out).epsilonEquals(-1, 0, .0001f));
        assertTrue(left.normal(segment, out).epsilonEquals(0, -1, .0001f));
        assertThrows(IllegalArgumentException.class, () -> geometry.segmentAt(2, .5f));
    }

    @Test void rejectsMalformedQuadsBeforeUpload() {
        for (int size : new int[]{0, 15, 65536 * 4 + 16}) {
            assertThrows(IllegalArgumentException.class, () -> RibbonGeometry.fromQuads(new float[size]));
        }
        float[] mixedLanes = new float[16];
        mixedLanes[7] = 2;
        assertThrows(IllegalArgumentException.class, () -> RibbonGeometry.fromQuads(mixedLanes));
    }
}
