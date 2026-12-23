package com.silverignis.render;

import com.badlogic.gdx.math.Vector3;
import com.silverignis.entities.Battlefield;

/**
 * Visual anchors in world space. X follows columns, Y is up and Z points toward the camera.
 * Columns and rows can be fractional. Offsets are fractions of a floor tile's width.
 * The caller owns the output. These positions do not determine collision or targeting.
 */
public final class CombatSpace {
    private static final float BODY_HEIGHT = .45f;
    private static final float CAST_HEIGHT = .55f;
    private static final float CAST_FORWARD = .40f;

    private CombatSpace() {}

    public static Vector3 tileCenter(float col, float row, Vector3 out) {
        return out.set(Battlefield.floorX(col), 0, Battlefield.floorZ(row));
    }

    public static Vector3 bodyCenter(float col, float row, Vector3 out) {
        return tileCenter(col, row, out).add(0, BODY_HEIGHT * Battlefield.panelFloorWidth(), 0);
    }

    public static float beamHeight() {
        return .66f * Battlefield.panelFloorWidth();
    }

    /** Leave the caster silhouette clear even at the widest point of the charge. */
    public static Vector3 beamOrigin(float col, float row, int facing, Vector3 out) {
        if (facing != -1 && facing != 1) throw new IllegalArgumentException("Expected facing -1 or +1");
        return tileCenter(col, row, out).add(.68f * facing * Battlefield.panelFloorWidth(), beamHeight(), 0);
    }

    /** Facing is the horizontal cast direction, independent of the creature and its pose. */
    public static Vector3 castOrigin(float col, float row, int facing, Vector3 out) {
        if (facing != -1 && facing != 1) throw new IllegalArgumentException("Expected facing -1 or +1");
        float width = Battlefield.panelFloorWidth();
        return tileCenter(col, row, out).add(facing * CAST_FORWARD * width, CAST_HEIGHT * width, 0);
    }
}
