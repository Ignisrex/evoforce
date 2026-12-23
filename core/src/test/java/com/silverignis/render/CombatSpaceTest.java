package com.silverignis.render;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.entities.Battlefield;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombatSpaceTest {
    private static final float EPS = .00001f;

    @Test void anchorsUseFloorUnitsAtEveryTileAndMirrorOnlyX() {
        float width = Battlefield.panelFloorWidth();
        Vector3 floor = new Vector3(), body = new Vector3(), left = new Vector3(), right = new Vector3();
        for (int row = 0; row < Battlefield.ROWS; row++) {
            for (int col = 0; col < Battlefield.COLS; col++) {
                assertSame(floor, CombatSpace.tileCenter(col, row, floor));
                assertSame(body, CombatSpace.bodyCenter(col, row, body));
                assertSame(left, CombatSpace.castOrigin(col, row, -1, left));
                assertSame(right, CombatSpace.castOrigin(col, row, 1, right));
                assertEquals(Battlefield.floorX(col), floor.x);
                assertEquals(Battlefield.floorZ(row), floor.z);
                assertEquals(0f, floor.y);
                assertTrue(body.epsilonEquals(floor.x, width * .45f, floor.z, EPS));
                assertTrue(left.epsilonEquals(floor.x - width * .4f, width * .55f, floor.z, EPS));
                assertTrue(right.epsilonEquals(floor.x + width * .4f, width * .55f, floor.z, EPS));
            }
        }
    }

    @Test void fractionalMovementInterpolatesWithoutSnappingOrClamping() {
        Vector3 start = CombatSpace.castOrigin(0, 0, 1, new Vector3());
        Vector3 end = CombatSpace.castOrigin(1, 1, 1, new Vector3());
        Vector3 actual = CombatSpace.castOrigin(.25f, .25f, 1, new Vector3());
        assertTrue(end.z < start.z);
        assertTrue(actual.epsilonEquals(start.lerp(end, .25f), EPS));
        assertEquals(Battlefield.floorX(-.5f), CombatSpace.tileCenter(-.5f, 0, actual).x);
    }

    @Test void rejectsNonHorizontalFacingAndMissingCamera() {
        assertThrows(IllegalArgumentException.class, () -> CombatSpace.castOrigin(1, 1, 0, new Vector3()));
        assertThrows(IllegalArgumentException.class, () -> CombatSpace.castOrigin(1, 1, 2, new Vector3()));
        var ui = RenderContext.screenSpace(null);
        assertEquals(new Vector2(3, 4), ui.project(3, 4, new Vector2()));
        assertThrows(IllegalStateException.class, () -> ui.project(3, 2, 4, new Vector2()));
    }
}
