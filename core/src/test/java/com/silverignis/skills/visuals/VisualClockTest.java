package com.silverignis.skills.visuals;

import com.silverignis.components.ActionController;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.render.RenderContext;
import com.silverignis.systems.combat.ContactResult;
import org.junit.jupiter.api.Test;

import static com.silverignis.skills.visuals.VisualClock.Policy.*;
import static com.silverignis.systems.FixedStepClock.DT;
import static org.junit.jupiter.api.Assertions.*;

class VisualClockTest {
    private final VisualState state = new VisualState();
    private final Director director = new Director();

    private static final class Director extends AbstractSkillVisual {
        final VisualClock blade = clock(CONFIRMED_HIT, 60);
        final VisualClock fire = clock(CONTINUE, 60);
        final VisualClock caster = clock(FOLLOW_CASTER, 60);
        final VisualClock manual = clock(MANUAL, 24);

        @Override protected void react(VisualEvent event, VisualState state, ParticleEngine engine) {
            if (event.equals(new VisualEvent.Enter(Phase.WINDUP))) blade.follow(Phase.WINDUP, 0, 12);
            if (event == VisualEvent.Lifecycle.INTERRUPTED) blade.hold();
        }

        @Override public void render(RenderContext rc, VisualState state) {}
    }

    private void enter(Phase phase) {
        state.phase = phase;
        state.phaseProgress = 0;
        director.onEvent(new VisualEvent.Enter(phase), state, null);
    }

    private void contact(ContactResult result) {
        director.onEvent(new VisualEvent.Contact(new VisualEvent.Point(1, 2, 3), result, null), state, null);
    }

    @Test void startupFitsAuthoredIntervalAndMissKeepsFixedTail() {
        for (int ticks : new int[]{1, 8, 17}) {
            enter(Phase.WINDUP);
            for (int i = 0; i < ticks; i++) {
                state.phaseProgress = (float) i / ticks;
                director.tick(DT, state);
                assertEquals(12 * state.phaseProgress, director.blade.frame(), .0001f);
            }
            enter(Phase.ACTIVE);
            assertEquals(12, director.blade.frame(0));
            director.tick(DT, state);
            assertEquals(12.5f, director.blade.frame(.5f));
            for (int i = 1; i < 20; i++) director.tick(DT, state);
            assertEquals(32, director.blade.frame());
        }
    }

    @Test void simultaneousContactsUseMaximumAndUnrelatedStopsOnlyAffectCasterClock() {
        var controller = new ActionController();
        director.blade.playFrom(12);
        for (int duration : new int[]{15, 15, 5}) {
            contact(new ContactResult(ContactResult.Outcome.HIT, duration, duration));
            controller.hitstop(duration);
        }
        for (int i = 0; i < 15; i++) {
            state.casterInHitstop = controller.inHitstop();
            director.tick(DT, state);
            assertEquals(12, director.blade.frame(.5f));
            assertEquals(0, director.caster.frame());
            controller.advance();
        }
        assertFalse(controller.inHitstop());
        assertEquals(15, director.fire.frame());
        controller.hitstop(20);
        state.casterInHitstop = controller.inHitstop();
        director.tick(DT, state);
        assertEquals(13, director.blade.frame());
        assertEquals(0, director.caster.frame());
        contact(new ContactResult(ContactResult.Outcome.HIT, 2, 2));
        director.tick(DT, state);
        assertEquals(13, director.blade.frame(0));
        director.tick(DT, state);
        director.tick(DT, state);
        assertEquals(14, director.blade.frame());
    }

    @Test void guardsAndLethalHitsDoNotHoldBlade() {
        contact(ContactResult.BLOCK);
        contact(ContactResult.ABSORBED);
        contact(new ContactResult(ContactResult.Outcome.PARRY, 12, 12));
        contact(ContactResult.HIT);
        state.casterInHitstop = true;
        director.tick(DT, state);
        assertEquals(1, director.blade.frame());
        assertEquals(0, director.caster.frame());
    }

    @Test void interruptionAndManualPlaybackKeepStableSamples() {
        enter(Phase.WINDUP);
        state.phaseProgress = .5f;
        director.tick(DT, state);
        director.onEvent(VisualEvent.Lifecycle.INTERRUPTED, state, null);
        director.onEvent(VisualEvent.Lifecycle.END, state, null);
        state.phaseProgress = 1;
        director.tick(DT, state);
        assertTrue(director.isDone());
        assertEquals(6, director.blade.frame(0));
        assertEquals(6, director.blade.frame(1));
        var manual = director.manual;
        assertEquals(0, manual.frame());
        manual.seekSeconds(.5f);
        assertEquals(12, manual.frame(0));
        manual.advanceSeconds(.25f);
        assertEquals(15, manual.frame(.5f));
        manual.hold();
        manual.advanceSeconds(1);
        assertEquals(.75f, manual.seconds(0));
        manual.resume();
        manual.advanceSeconds(.25f);
        assertEquals(24, manual.frame());
    }
}
