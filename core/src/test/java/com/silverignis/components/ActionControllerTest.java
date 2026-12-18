package com.silverignis.components;

import com.silverignis.animation.ActionPose;
import com.silverignis.components.Action.Phase;
import com.silverignis.skills.FrameData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Each loop body is one tick: look (as an instance would), then advance. */
class ActionControllerTest {

    private final ActionController controller = new ActionController();

    @Test
    void onlyTheStunnedSideShakesDuringHitstop() {
        controller.begin(new FrameData(6, 12, 6));
        controller.hitstop(2);
        assertTrue(controller.inHitstop());
        assertEquals(0, controller.hitShake(), "attacker does not shake");

        controller.stun(10);
        int first = controller.hitShake();
        controller.advance();
        assertEquals(-first, controller.hitShake());
        assertNotEquals(0, first);
        controller.advance();
        assertFalse(controller.inHitstop());
        assertEquals(0, controller.hitShake());
    }

    @Test
    void everyFrameIsSeenExactlyOnce() {
        Action a = controller.begin(new FrameData(6, 12, 6));
        int startup = 0, active = 0, recovery = 0;
        for (int i = 0; i < 24; i++) {
            assertFalse(controller.isNeutral(), "tick " + i);
            switch (a.phase()) {
                case STARTUP  -> startup++;
                case ACTIVE   -> active++;
                case RECOVERY -> recovery++;
                case DONE     -> fail("ended early at tick " + i);
            }
            controller.advance();
        }
        assertEquals(6, startup);
        assertEquals(12, active);
        assertEquals(6, recovery);

        // Neutral on the very next tick: a 24-frame action frees input on tick 25.
        assertTrue(controller.isNeutral());
        assertEquals(Phase.DONE, a.phase());
        assertFalse(a.interrupted());
    }

    @Test
    void zeroStartupBeginsActive() {
        Action a = controller.begin(new FrameData(0, 3, 0));
        for (int i = 0; i < 3; i++) {
            assertEquals(Phase.ACTIVE, a.phase());
            controller.advance();
        }
        assertTrue(controller.isNeutral());
    }

    @Test
    void lastFrameIsReportedOncePerPhase() {
        Action a = controller.begin(new FrameData(2, 3, 0));
        boolean[] expected = { false, false, false, false, true };
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], a.isLastFrameOf(Phase.ACTIVE), "tick " + i);
            controller.advance();
        }
    }

    @Test
    void interruptEndsTheActionAndMarksIt() {
        Action a = controller.begin(new FrameData(6, 12, 6));
        controller.advance();
        controller.interrupt();
        assertTrue(a.interrupted());
        assertEquals(Phase.DONE, a.phase());
        assertTrue(controller.isNeutral());
    }

    @Test
    void chainOpensOnlyAfterActive() {
        controller.begin(new FrameData(2, 2, 2));
        for (int i = 0; i < 4; i++) {
            assertFalse(controller.canChain(), "tick " + i);
            controller.advance();
        }
        assertTrue(controller.canChain());
    }

    @Test
    void chainingEndsTheOldActionWithoutInterruptingIt() {
        Action first = controller.begin(new FrameData(1, 1, 5));
        controller.advance();
        controller.advance();
        assertEquals(Phase.RECOVERY, first.phase());

        Action second = controller.begin(new FrameData(4, 1, 0));
        assertEquals(Phase.DONE, first.phase());
        assertFalse(first.interrupted());
        assertSame(second, controller.current());
        assertEquals(Phase.STARTUP, second.phase());
    }

    @Test
    void freeActionHasReachedEverything() {
        assertTrue(Action.FREE.reached(Phase.ACTIVE));
        assertFalse(Action.FREE.interrupted());
    }

    @Test
    void stunBlocksNeutralForItsLength() {
        controller.stun(3);
        for (int i = 0; i < 3; i++) {
            assertFalse(controller.isNeutral(), "tick " + i);
            assertTrue(controller.isStunned(), "tick " + i);
            controller.advance();
        }
        assertTrue(controller.isNeutral());
        assertFalse(controller.isStunned());
    }

    @Test
    void stunInterruptsTheAction() {
        Action a = controller.begin(new FrameData(6, 12, 6));
        controller.stun(5);
        assertTrue(a.interrupted());
        assertNull(controller.current());
        assertFalse(controller.isNeutral());
    }

    @Test
    void zeroStunDoesNothing() {
        Action a = controller.begin(new FrameData(6, 12, 6));
        controller.stun(0);
        assertFalse(a.interrupted());
        assertSame(a, controller.current());
    }

    @Test
    void stunKeepsTheLargerValue() {
        controller.stun(10);
        controller.advance();
        controller.advance();
        controller.stun(2);
        for (int i = 0; i < 7; i++) controller.advance();
        assertTrue(controller.isStunned());
        controller.advance();
        assertTrue(controller.isNeutral());
    }

    @Test
    void stunDecaysPerHit() {
        controller.stun(10);
        controller.stun(100);
        assertNeutralAfterExactly(95);
    }

    @Test
    void decayStopsAtTheFloor() {
        for (int i = 0; i < 12; i++) controller.stun(1);
        controller.stun(100);
        assertNeutralAfterExactly(50);
    }

    @Test
    void restunCountsForTheComboButNotDecay() {
        controller.stun(10);
        for (int i = 0; i < 3; i++) controller.restun(10);
        assertEquals(4, controller.comboHits());
        controller.stun(100);
        assertNeutralAfterExactly(95);
        assertEquals(0, controller.comboHits());
    }

    @Test
    void restunUsesTheScaleOfTheHitItFollows() {
        controller.stun(10);
        controller.stun(10);
        controller.restun(100);
        assertNeutralAfterExactly(95);
    }

    @Test
    void restunKeepsTheLargerValue() {
        controller.stun(20);
        controller.restun(5);
        assertNeutralAfterExactly(20);
    }

    @Test
    void restunInterruptsTheAction() {
        Action a = controller.begin(new FrameData(6, 12, 6));
        controller.restun(5);
        assertTrue(a.interrupted());
        assertNull(controller.current());
    }

    private void assertNeutralAfterExactly(int advances) {
        for (int i = 0; i < advances - 1; i++) controller.advance();
        assertTrue(controller.isStunned());
        controller.advance();
        assertTrue(controller.isNeutral());
    }

    @Test
    void decayResetsWhenStunEnds() {
        controller.stun(2);
        controller.advance();
        controller.advance();
        controller.stun(10);
        for (int i = 0; i < 9; i++) controller.advance();
        assertTrue(controller.isStunned());
        controller.advance();
        assertTrue(controller.isNeutral());
    }

    @Test
    void hitstopPausesTheAction() {
        Action a = controller.begin(new FrameData(2, 2, 2));
        controller.advance();
        controller.hitstop(3);
        for (int i = 0; i < 3; i++) {
            controller.advance();
            assertEquals(Phase.STARTUP, a.phase(), "tick " + i);
            assertEquals(1, a.frame(), "tick " + i);
        }
        controller.advance();
        assertEquals(Phase.ACTIVE, a.phase());
    }

    @Test
    void hitstopPausesTheStun() {
        controller.stun(2);
        controller.hitstop(2);
        for (int i = 0; i < 3; i++) controller.advance();
        assertTrue(controller.isStunned());
        controller.advance();
        assertTrue(controller.isNeutral());
    }

    @Test
    void guardNeedsANeutralController() {
        controller.begin(new FrameData(2, 2, 2));
        assertFalse(controller.raiseGuard(), "committed");
        controller.interrupt();
        controller.stun(3);
        assertFalse(controller.raiseGuard(), "stunned");
        for (int i = 0; i < 3; i++) controller.advance();
        assertTrue(controller.raiseGuard());
    }

    @Test
    void guardCannotCancelAnAction() {
        Action a = controller.begin(new FrameData(2, 2, 4));
        while (controller.current() != null) {
            assertFalse(controller.raiseGuard(), a.phase().toString());
            controller.advance();
        }
        assertTrue(controller.raiseGuard());
    }

    @Test
    void aGuardRaisedWithoutParryOpensNoWindow() {
        assertTrue(controller.raiseGuard(false));
        assertTrue(controller.isGuarding());
        assertFalse(controller.canParry());
    }

    @Test
    void guardingIsNotNeutral() {
        controller.raiseGuard();
        assertTrue(controller.isGuarding());
        assertFalse(controller.isNeutral());
        assertFalse(controller.canChain());
        controller.dropGuard();
        assertFalse(controller.isGuarding());
        assertTrue(controller.isNeutral());
    }

    @Test
    void fullMeterHoldsForConfiguredDuration() {
        controller.raiseGuard();
        assertGuardDropsAfterExactly(ActionController.GUARD_HOLD_TICKS);
        assertEquals(0f, controller.guardRatio());
    }

    @Test
    void guardBreaksAtTwoSecondsAndRechargesInSeventyFiveTicks() {
        assertTrue(controller.raiseGuard());
        for (int i = 0; i < 119; i++) controller.advance();
        assertTrue(controller.isGuarding());
        controller.advance();
        assertFalse(controller.isGuarding());
        assertEquals(1, controller.guardBreaks());
        assertEquals(0f, controller.guardRatio());
        for (int i = 0; i < 74; i++) controller.advance();
        assertEquals(74f / 75f, controller.guardRatio());
        controller.advance();
        assertEquals(1f, controller.guardRatio());
    }

    @Test
    void oneTickOfRechargeSupportsTwoTicksWithoutUnderflow() {
        controller.raiseGuard();
        for (int i = 0; i < ActionController.GUARD_HOLD_TICKS; i++) controller.advance();
        for (int i = 0; i <= ActionController.GUARD_BREAK_LOCKOUT; i++) controller.advance();
        assertTrue(controller.raiseGuard());
        assertGuardDropsAfterExactly(2);
        assertEquals(0f, controller.guardRatio());
    }

    @Test
    void partMeterGivesAShorterHold() {
        controller.raiseGuard();
        for (int i = 0; i < 60; i++) controller.advance();
        controller.dropGuard();
        for (int i = 0; i < ActionController.GUARD_LOCKOUT; i++) controller.advance();
        assertTrue(controller.raiseGuard());
        assertGuardDropsAfterExactly(ActionController.GUARD_HOLD_TICKS - 60);
    }

    @Test
    void cannotReRaiseDuringTheLockout() {
        controller.raiseGuard();
        controller.dropGuard();
        for (int i = 0; i < ActionController.GUARD_LOCKOUT; i++) {
            assertTrue(controller.guardLocked(), "tick " + i);
            assertFalse(controller.raiseGuard(), "tick " + i);
            controller.advance();
        }
        assertFalse(controller.guardLocked());
        assertTrue(controller.raiseGuard());
    }

    @Test
    void droppingWithoutAGuardStartsNoLockout() {
        controller.dropGuard();
        assertFalse(controller.guardLocked());
        assertTrue(controller.raiseGuard());
    }

    @Test
    void meterRefillsOnlyAfterTheLockout() {
        controller.raiseGuard();
        for (int i = 0; i < 30; i++) controller.advance();
        controller.dropGuard();
        float drained = (ActionController.GUARD_HOLD_TICKS - 30) / (float) ActionController.GUARD_HOLD_TICKS;
        for (int i = 0; i < ActionController.GUARD_LOCKOUT; i++) controller.advance();
        assertEquals(drained, controller.guardRatio());
        controller.advance();
        assertEquals(drained + 1f / ActionController.GUARD_REFILL_TICKS, controller.guardRatio(), 0.000001f);
    }

    @Test
    void meterRefillsDuringAnAction() {
        controller.raiseGuard();
        for (int i = 0; i < 30; i++) controller.advance();
        controller.dropGuard();
        controller.begin(new FrameData(40, 40, 40));
        for (int i = 0; i < ActionController.GUARD_LOCKOUT + 30; i++) controller.advance();
        assertEquals(1f, controller.guardRatio());
    }

    @Test
    void emptyingTheMeterUsesTheLongerLockout() {
        controller.raiseGuard();
        for (int i = 0; i < ActionController.GUARD_HOLD_TICKS; i++) controller.advance();
        for (int i = 0; i < ActionController.GUARD_BREAK_LOCKOUT; i++) {
            assertTrue(controller.guardLocked(), "tick " + i);
            controller.advance();
        }
        assertFalse(controller.guardLocked());
        assertFalse(controller.raiseGuard(), "meter still empty");
        controller.advance();
        assertTrue(controller.raiseGuard());
    }

    @Test
    void parryWindowIsExact() {
        controller.raiseGuard();
        for (int i = 0; i < ActionController.PARRY_WINDOW; i++) {
            assertTrue(controller.canParry(), "tick " + i);
            controller.advance();
        }
        assertFalse(controller.canParry());
        assertTrue(controller.isGuarding());
    }

    @Test
    void aParryRestartsTheWindow() {
        controller.raiseGuard();
        for (int i = 0; i < ActionController.PARRY_WINDOW - 1; i++) controller.advance();
        controller.parried();
        for (int i = 0; i < ActionController.PARRY_WINDOW; i++) {
            assertTrue(controller.canParry(), "tick " + i);
            controller.advance();
        }
        assertFalse(controller.canParry());
    }

    @Test
    void noParryWithoutAGuard() {
        assertFalse(controller.canParry());
    }

    @Test
    void hitstopPausesTheGuard() {
        controller.raiseGuard();
        controller.hitstop(5);
        for (int i = 0; i < 5; i++) controller.advance();
        assertEquals(1f, controller.guardRatio());
        for (int i = 0; i < ActionController.PARRY_WINDOW; i++) {
            assertTrue(controller.canParry(), "tick " + i);
            controller.advance();
        }
        assertFalse(controller.canParry());
    }

    @Test
    void stunAndBeginDropTheGuard() {
        controller.raiseGuard();
        controller.stun(3);
        assertFalse(controller.isGuarding());
        assertEquals(ActionController.GUARD_LOCKOUT > 0, controller.guardLocked());

        ActionController other = new ActionController();
        other.raiseGuard();
        other.begin(new FrameData(1, 1, 1));
        assertFalse(other.isGuarding());
    }

    private void assertGuardDropsAfterExactly(int advances) {
        for (int i = 0; i < advances - 1; i++) controller.advance();
        assertTrue(controller.isGuarding());
        controller.advance();
        assertFalse(controller.isGuarding());
    }

    @Test
    void cannotChainWhileStunned() {
        controller.stun(3);
        for (int i = 0; i < 3; i++) {
            assertFalse(controller.canChain(), "tick " + i);
            controller.advance();
        }
        assertTrue(controller.canChain());
    }

    @Test
    void recoveryCanBeCancelledButAStepCannotCancelAStep() {
        controller.begin(new FrameData(1, 1, 2));
        assertFalse(controller.canChain(), "startup");
        assertFalse(controller.canStep(), "startup");
        controller.advance();
        assertFalse(controller.canChain(), "active");
        controller.advance();
        assertTrue(controller.canChain(), "cast recovery links");
        assertTrue(controller.canStep(), "cast recovery steps");

        controller.begin(ActionController.STEP, ActionPose.MOVE);
        assertFalse(controller.canChain(), "step active");
        for (int i = 0; i < 4; i++) controller.advance();
        assertTrue(controller.canChain(), "step recovery links");
        assertFalse(controller.canStep(), "step recovery does not step");
        for (int i = 0; i < 3; i++) controller.advance();
        assertTrue(controller.canStep(), "free again");
    }
}
