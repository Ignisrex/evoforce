package com.silverignis.environment;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PoolBasinTest {
    private final PoolBasin pool = new PoolBasin(new BoundingBox(
        new Vector3(-.9f, 0, -.9f), new Vector3(.9f, 0, .9f)));
    private static final int CENTER = 128 * PoolBasin.SIZE + 128;
    private static final float OFFSET = 1f / PoolBasin.SIZE;

    @Test
    void slopedBedUsesHighestSubmergedSurfaceAndIgnoresOverhang() {
        for (float height : new float[] {-.7f, -.2f, .5f}) {
            pool.accept(new Vector3(-1, height - .1f, -1), new Vector3(1, height + .1f, -1),
                new Vector3(0, height, 1));
        }
        assertEquals(.2f - OFFSET * .1f, pool.depth[CENTER], .00001f);
        assertEquals(1f, pool.shore[CENTER]);
    }

    @Test
    void verticalWallHasShorelineEvenWithoutProjectedArea() {
        pool.accept(new Vector3(.25f, -1, -1), new Vector3(.25f, -1, 1), new Vector3(.25f, 1, 0));
        assertEquals(.25f - OFFSET, pool.shore[CENTER], .00001f);
        assertEquals(1f, pool.depth[CENTER]);
    }

    @Test
    void bankCrossingUsesSameWaterlineForEitherWinding() {
        Vector3 a = new Vector3(-1, -.75f, -1);
        Vector3 b = new Vector3(1, .25f, -1);
        Vector3 c = new Vector3(1, .25f, 2);
        for (boolean reverse : new boolean[]{false, true}) {
            PoolBasin map = new PoolBasin(new BoundingBox(
                new Vector3(-.9f, 0, -.9f), new Vector3(.9f, 0, .9f)));
            map.accept(reverse ? b : a, reverse ? a : b, c);
            assertEquals(.5f - OFFSET, map.shore[CENTER], .00001f);
            assertEquals(.25f - .5f * OFFSET, map.depth[CENTER], .00001f);
        }
    }
}
