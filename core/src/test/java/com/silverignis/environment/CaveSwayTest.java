package com.silverignis.environment;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CaveSwayTest {
    @Test
    void translatedAndRotatedPlantKeepsItsRootsAndLoopsWithoutDrift() {
        Matrix4 pose = new CrystalCave.Placement("plant", 7, -.02f, -2, -1, 0, .88f).transform();
        Vector3 root = new Vector3(.3f, 0, -.1f).mul(pose);
        Vector3 tip = new Vector3(Vector3.Y).mul(pose);
        CaveSway sway = new CaveSway(pose, .07f, .6f);
        sway.apply(0);
        float[] first = pose.val.clone();
        boolean moved = false;
        for (int i = 1; i <= 480; i++) {
            sway.apply(i / 60f);
            assertTrue(root.epsilonEquals(new Vector3(.3f, 0, -.1f).mul(pose), .00001f));
            float displacement = tip.dst(new Vector3(Vector3.Y).mul(pose));
            assertTrue(displacement <= .07f * .88f);
            moved |= displacement > .04f;
        }
        assertTrue(moved);
        assertArrayEquals(first, pose.val, .0001f);
    }
}
