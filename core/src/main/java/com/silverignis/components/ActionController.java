package com.silverignis.components;

import com.silverignis.animation.ActionPose;
import com.silverignis.skills.FrameData;

public final class ActionController {

    private Action current;

    private static final float DECAY_STEP = 0.05f;
    private static final float DECAY_FLOOR = 0.5f;
    public static final FrameData STEP = new FrameData(0, 4, 3);

    private int stunFrames;
    private int stunHits;
    private int comboHits;
    private int hitstopFrames;

    public static final int PARRY_WINDOW = 12;
    public static final int GUARD_HOLD_TICKS = 120;
    public static final int GUARD_REFILL_TICKS = 75;
    // Integer units keep both durations exact when tuned independently.
    private static final int GUARD_MAX = GUARD_HOLD_TICKS * GUARD_REFILL_TICKS;
    private static final int GUARD_DRAIN = GUARD_MAX / GUARD_HOLD_TICKS;
    private static final int GUARD_REGEN = GUARD_MAX / GUARD_REFILL_TICKS;
    // Lockouts are switched off for playtesting; they were 10 and 40 frames.
    public static final int GUARD_LOCKOUT = 0;
    public static final int GUARD_BREAK_LOCKOUT = 0;
    public static final int PARRY_STOP = 12;

    private boolean guarding;
    private int guardMeter = GUARD_MAX;
    private int guardLockout;
    private int guardBreaks;
    private int parryAge;

    public Action begin(FrameData frames) {
        return begin(frames, ActionPose.ATTACK);
    }

    public Action begin(FrameData frames, ActionPose pose) {
        dropGuard();
        if (current != null) current.end(false);
        current = new Action(frames, pose);
        return current;
    }


    public void advance() {
        if (hitstopFrames > 0) { hitstopFrames--; return; }
        if (guarding) {
            parryAge++;
            guardMeter = Math.max(0, guardMeter - GUARD_DRAIN);
            if (guardMeter == 0) {
                guardBreaks++;
                endGuard(GUARD_BREAK_LOCKOUT);
            }
            return;
        }
        //handle guard lockout when abused and guardRegen when not guarding
        if (guardLockout > 0) guardLockout--;
        else guardMeter = Math.min(GUARD_MAX, guardMeter + GUARD_REGEN);

        if (current != null) {
            current.step();
            if (current.phase() == Action.Phase.DONE) current = null;
            return;
        }
        if (stunFrames > 0 && --stunFrames == 0) { stunHits = 0; comboHits = 0; }
    }

    public void interrupt(){
        if (current == null) return;
        current.end(true);
        current = null;
    }

    public void stun(int frames) {
        if (frames <= 0) return;
        dropGuard();
        interrupt();
        stunFrames = Math.max(stunFrames, Math.round(frames * decay(stunHits)));
        stunHits++;
        comboHits++;
    }

    /** A further hit of a multi-hit skill: stuns at the scale of the hit it follows and does not step decay. */
    public void restun(int frames) {
        if (frames <= 0) return;
        dropGuard();
        interrupt();
        stunFrames = Math.max(stunFrames, Math.round(frames * decay(Math.max(stunHits - 1, 0))));
        comboHits++;
    }

    private static float decay(int hits) { return Math.max(DECAY_FLOOR, 1f - DECAY_STEP * hits); }

    public void hitstop(int frames) { hitstopFrames = Math.max(hitstopFrames, frames); }

    public boolean inHitstop() { return hitstopFrames > 0; }

    public boolean raiseGuard() { return raiseGuard(true); }

    /** Without {@code parry} the guard opens no parry window. */
    public boolean raiseGuard(boolean parry) {
        if (!isNeutral() || guardLockout > 0 || guardMeter == 0) return false;
        guarding = true;
        parryAge = parry ? 0 : PARRY_WINDOW;
        return true;
    }

    public void dropGuard() { endGuard(GUARD_LOCKOUT); }

    private void endGuard(int lockout) {
        if (!guarding) return;
        guarding = false;
        guardLockout = lockout;
    }

    public boolean isGuarding() { return guarding; }

    public boolean canParry() { return guarding && parryAge < PARRY_WINDOW; }

    public void parried() { parryAge = 0; }

    public float guardRatio() { return guardMeter / (float) GUARD_MAX; }

    /** Monotonic so observers also see a break between render frames. */
    public int guardBreaks() { return guardBreaks; }

    public boolean guardLocked() { return guardLockout > 0; }

    /** -1, 0 or +1: the side a struck combatant leans to this frame. Only the victim shakes. */
    public int hitShake() {
        if (stunFrames == 0 || hitstopFrames == 0) return 0;
        return hitstopFrames % 2 == 0 ? 1 : -1;
    }

    /** Hits taken in the current stun; 0 once it ends. */
    public int comboHits() { return comboHits; }

    public int remainingHitstun() { return stunFrames; }
    public boolean isStunned() { return stunFrames > 0; }

    public boolean isNeutral() { return current == null && stunFrames == 0 && !guarding;}

    public boolean canChain() { return !guarding && stunFrames == 0 && (current == null || current.reached(Action.Phase.RECOVERY)); }

    public boolean canStep() { return canChain() && (current == null || current.pose() != ActionPose.MOVE);}

    public Action current() { return current; }
}
