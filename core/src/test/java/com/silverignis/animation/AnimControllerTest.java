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

    @Test void hitstopFreezesPoseButNotFlash() {
        anim.enterHurt();
        assertEquals(.60f, anim.hurtFlash(), .001f);
        ticks(1, true);
        assertEquals(.40f, anim.hurtFlash(), .001f);
        ticks(1, true);
        assertEquals(.20f, anim.hurtFlash(), .001f);
        ticks(1, true);
        assertEquals(0f, anim.hurtFlash());
        ticks(14, false);
        assertEquals(AnimState.HURT, anim.getState());
        ticks(2, false);
        assertEquals(AnimState.IDLE, anim.getState());
    }

    @Test void closelySpacedHitsDoNotProlongThePulse() {
        anim.enterHurt();
        for (int i = 0; i < 3; i++) {
            anim.enterHurt();
            ticks(1, false);
        }
        assertEquals(0f, anim.hurtFlash());
    }

    @Test void beamTicksStayDimUntilTwelveQuietTicks() {
        anim.holdHurt(true);
        anim.enterHurt();
        for (int gap : new int[]{7, 7, 11}) {
            ticks(gap, false);
            anim.enterHurt();
            assertEquals(.18f, anim.hurtFlash(), .001f);
        }
        ticks(12, false);
        anim.enterHurt();
        assertEquals(.60f, anim.hurtFlash(), .001f);
        anim.enterDeath();
        assertEquals(0f, anim.hurtFlash());
    }
}
