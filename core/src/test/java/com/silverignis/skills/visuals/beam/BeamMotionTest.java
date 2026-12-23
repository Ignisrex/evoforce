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
        return motion.sample(state, 1f);
    }

    @Test void coversExactlyTheAvailableLaneInEitherDirection() {
        for (int facing : new int[]{1, -1}) {
            for (int col = 0; col < Battlefield.COLS; col++) {
                int reach = facing == 1 ? Battlefield.COLS - 1 - col : col;
                assertEquals(reach > 0, sample(col, facing, 10, 42));
                if (reach == 0) continue;
                assertEquals(reach - .18f, motion.tiles, .0001f);
                var origin = CombatSpace.beamOrigin(col, 1, facing, new Vector3());
                var matrix = motion.core;
                assertTrue(origin.epsilonEquals(new Vector3().mul(matrix), .0001f));
                assertEquals(Battlefield.floorX(state.farCol + .5f * facing),
                    new Vector3(Vector3.X).mul(matrix).x, .0001f);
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
            assertEquals(.8f, motion.opacity, .001f);
            assertTrue(motion.fins.getTranslation(new Vector3()).epsilonEquals(
                motion.streaks.getTranslation(new Vector3()), .001f));
        }
    }

    @Test void focusChargesBeforeTheLaneAndGoesDarkInRecovery() {
        sample(2, 1, 10, 42);
        state.phase = Phase.WINDUP;
        state.phaseProgress = .75f;
        state.casterPos.set(1, 0, 2);
        assertFalse(motion.sample(state, 1));
        assertEquals(.75f, motion.charge);
        state.phase = Phase.RECOVERY;
        assertFalse(motion.sample(state, 1));
        assertEquals(0f, motion.charge);
        assertEquals(0f, motion.opacity);
    }

    @Test void chargeContractsOntoTheLaunchPointBeforeTheTwinkle() {
        for (int facing : new int[]{-1,1}) {
            sample(3, facing, 0, 42);
            state.phase = Phase.WINDUP;
            state.phaseProgress = 6f/13;
            assertFalse(motion.sample(state,1));
            assertEquals(1f, motion.ball);
            assertEquals(.68f, (motion.origin.x - Battlefield.floorX(3))*facing/Battlefield.panelFloorWidth(), .0001f);
            assertEquals(.66f * Battlefield.panelFloorWidth(), motion.origin.y, .0001f);
            assertTrue(motion.origin.epsilonEquals(new Vector3().mul(motion.orb), .0001f));
            assertTrue(motion.origin.epsilonEquals(new Vector3().mul(motion.gather), .0001f));
            state.phaseProgress = 9f/13;
            assertFalse(motion.sample(state,1));
            assertEquals(0f, motion.ball);
        }
    }

    @Test void particlesFollowBothEdgesOfTheCollapsingShaft() {
        for (int facing : new int[]{-1, 1}) {
            for (int side : new int[]{-1, 1}) {
                assertTrue(sample(3, facing, 20, 42));
                var edge = BeamMotion.edge(state, side);
                Vector3 start = new Vector3();
                edge.point(start);
                Vector3 peak = start.cpy();
                edge.scatter(peak, new java.util.Random(42));
                assertTrue((peak.x - start.x) * facing > 0);
                assertTrue(Math.abs(peak.x - start.x) < Math.abs(BeamMotion.span(state, start)));
                assertTrue((peak.y - start.y) * side > 0);
                assertTrue((peak.z - start.z) * side < 0);

                sample(3, facing, 41, 42);
                Vector3 end = start.cpy();
                edge.scatter(end, new java.util.Random(42));
                assertEquals(peak.x, end.x);
                assertEquals(.05f * (peak.y - start.y), end.y - start.y, .0001f);
            }
        }
    }

    @Test void flowAcceleratesCruisesAndBrakes() {
        float cruise = BeamMotion.travel(.5f) - BeamMotion.travel(.45f);
        assertTrue(BeamMotion.travel(.05f) < cruise);
        assertEquals(cruise, BeamMotion.travel(.3f) - BeamMotion.travel(.25f), .0001f);
        assertTrue(BeamMotion.travel(1f) - BeamMotion.travel(.95f) < cruise);
        assertEquals(1f, BeamMotion.travel(1f), .0001f);
    }
}
