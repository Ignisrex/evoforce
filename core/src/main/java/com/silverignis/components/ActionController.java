package com.silverignis.components;

import com.silverignis.animation.ActionPose;
import com.silverignis.skills.FrameData;

public final class ActionController {

    private Action current;

    private static final float DECAY_STEP = 0.05f;
    private static final float DECAY_FLOOR = 0.5f;

    private int stunFrames;
    private int stunHits;
    private int comboHits;
    private int hitstopFrames;

    public Action begin(FrameData frames) {
        return begin(frames, ActionPose.ATTACK);
    }

    public Action begin(FrameData frames, ActionPose pose) {
        if (current != null) current.end(false);
        current = new Action(frames, pose);
        return current;
    }


    public void advance() {
        if (hitstopFrames > 0) { hitstopFrames--; return; }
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
        interrupt();
        stunFrames = Math.max(stunFrames, Math.round(frames * decay(stunHits)));
        stunHits++;
        comboHits++;
    }

    /** A further hit of a multi-hit skill: stuns at the scale of the hit it follows and does not step decay. */
    public void restun(int frames) {
        if (frames <= 0) return;
        interrupt();
        stunFrames = Math.max(stunFrames, Math.round(frames * decay(Math.max(stunHits - 1, 0))));
        comboHits++;
    }

    private static float decay(int hits) { return Math.max(DECAY_FLOOR, 1f - DECAY_STEP * hits); }

    public void hitstop(int frames) { hitstopFrames = Math.max(hitstopFrames, frames); }

    public boolean inHitstop() { return hitstopFrames > 0; }

    /** -1, 0 or +1: the side a struck combatant leans to this frame. Only the victim shakes. */
    public int hitShake() {
        if (stunFrames == 0 || hitstopFrames == 0) return 0;
        return hitstopFrames % 2 == 0 ? 1 : -1;
    }

    /** Hits taken in the current stun; 0 once it ends. */
    public int comboHits() { return comboHits; }

    public boolean isStunned() { return stunFrames > 0; }

    public boolean isNeutral() { return current == null && stunFrames == 0;}

    public boolean canChain() { return stunFrames == 0 && (current == null || current.reached(Action.Phase.RECOVERY)); }

    public Action current() { return current; }
}
