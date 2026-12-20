package com.silverignis.animation;

import com.badlogic.gdx.utils.Array;
import com.silverignis.systems.FixedStepClock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnimControllerTest {
    private final AnimController anim = new AnimController(new AnimSet(new FrameClip(new Array<>(), 8, true)));

    private void ticks(int count, boolean frozen) {
        for (int i = 0; i < count; i++) anim.update(FixedStepClock.DT, frozen);
    }

    @Test void flashHoldsThroughHitstopAndFadesOverFifteenTicks() {
        anim.holdHurt(true);
        anim.enterHurt();
        ticks(15, true);
        assertEquals(.70f, anim.hurtFlash(), .001f);
        ticks(5, false);
        assertEquals(.70f * 10 / 15, anim.hurtFlash(), .001f);
        ticks(10, false);
        assertEquals(0f, anim.hurtFlash(), .001f);
    }

    @Test void flashRestartsOnRepeatHitsAndEndsOnDeath() {
        anim.enterHurt();
        ticks(7, false);
        anim.enterHurt();
        assertEquals(.70f, anim.hurtFlash(), .001f);
        anim.enterDeath();
        assertEquals(0f, anim.hurtFlash());
    }

    @Test void hitstopPreservesMinimumHurtPose() {
        anim.enterHurt();
        ticks(15, true);
        ticks(14, false);
        assertEquals(AnimState.HURT, anim.getState());
        ticks(2, false);
        assertEquals(AnimState.IDLE, anim.getState());
    }
}
