package com.silverignis.skills.visuals.beam;

import com.badlogic.gdx.math.Vector3;
import com.silverignis.entities.Battlefield;
import com.silverignis.render.CombatSpace;
import com.silverignis.skills.SkillTargeting;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.VisualState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BeamMotionTest {
    private final BeamMotion motion = new BeamMotion();
    private final VisualState state = new VisualState();

    private boolean sample(int col, int facing, int frame, int frames) {
        var span = SkillTargeting.beam(col, 1, facing);
        state.phase = Phase.ACTIVE;
        state.row = 1;
        state.dir = facing;
        state.nearCol = span.firstCol();
        state.farCol = span.lastCol();
        state.activeFrames = frames;
        state.phaseProgress = (float) frame / frames;
        return motion.sample(state, 1f, .3f, .7f, 1f);
    }

    @Test void coversExactlyTheAvailableLaneInEitherDirection() {
        for (int facing : new int[]{1, -1}) {
            for (int col = 0; col < Battlefield.COLS; col++) {
                int reach = facing == 1 ? Battlefield.COLS - 1 - col : col;
                assertEquals(reach > 0, sample(col, facing, 10, 42));
                if (reach == 0) continue;
                assertEquals(reach + .1f, motion.tiles, .0001f);
                var origin = CombatSpace.castOrigin(col, 1, facing, new Vector3());
                for (var matrix : new com.badlogic.gdx.math.Matrix4[]{motion.core, motion.shell}) {
                    assertTrue(origin.epsilonEquals(new Vector3().mul(matrix), .0001f));
                    assertEquals(Battlefield.floorX(state.farCol + .5f * facing),
                        new Vector3(Vector3.X).mul(matrix).x, .0001f);
                }
            }
        }
    }

    @Test void collapsesAtTheEndOfDifferentActiveDurations() {
        for (int frames : new int[]{21, 42, 80}) {
            assertTrue(sample(0, 1, frames / 2, frames));
            float peak = motion.core.getScaleY();
            sample(0, 1, (int) (.89f * (frames - 1)), frames);
            assertEquals(peak, motion.core.getScaleY(), .0001f);
            sample(0, 1, frames - 1, frames);
            assertEquals(.05f * peak, motion.core.getScaleY(), .0001f);
            assertTrue(motion.opacity < .2f);
        }
    }

    @Test void spinAcceleratesCruisesAndBrakes() {
        float cruise = BeamMotion.rotation(.5f) - BeamMotion.rotation(.45f);
        assertTrue(BeamMotion.rotation(.05f) < cruise);
        assertEquals(cruise, BeamMotion.rotation(.3f) - BeamMotion.rotation(.25f), .0001f);
        assertTrue(BeamMotion.rotation(1f) - BeamMotion.rotation(.95f) < cruise);
        assertEquals(1f, BeamMotion.rotation(1f), .0001f);
    }
}
