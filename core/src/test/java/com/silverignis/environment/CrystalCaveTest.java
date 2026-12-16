package com.silverignis.environment;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CrystalCaveTest {
    @Test
    void reviewLayoutHasOneOfEachAndKeepsPropPivotsOutsideFlatZone() {
        var layout = CrystalCave.layout();
        assertEquals(8, layout.size());
        assertEquals(8, layout.stream().map(CrystalCave.Placement::file).distinct().count());
        for (var p : layout) {
            assertTrue(p.scale() > 0);
            if (p.file().startsWith("models/props/")) {
                assertTrue(Math.abs(p.x()) > 6.2f || p.z() < -3.5f || p.z() > 3.2f, p.file());
                assertEquals(-.02f, p.y(), .0001f);
            } else {
                assertArrayEquals(new com.badlogic.gdx.math.Matrix4().val, p.transform().val);
            }
        }
    }

    @Test
    void standaloneCrystalMatchesBlenderAxisConversionAndRotationOrder() {
        var crystal = CrystalCave.layout().stream()
            .filter(p -> p.file().endsWith("/prism.glb")).findFirst().orElseThrow();
        var matrix = crystal.transform();
        Vector3 pivot = new Vector3().mul(matrix);
        assertTrue(pivot.epsilonEquals(6.94f, -.02f, .22f, .0001f));
        // A local +Z point in Blender becomes +Y before Java placement.
        Vector3 tip = new Vector3(0, 1, 0).mul(matrix);
        assertTrue(tip.epsilonEquals(6.58774f, .99818f, .14492f, .001f), tip.toString());
    }
}
