package com.silverignis.components;

import com.silverignis.animation.ActionPose;
import com.silverignis.skills.FrameData;

public final class ActionController {

    private Action current;

    private static final float[] STUN_DECAY = {1f, 0.8f, 0.6f, 0.4f, 0.2f};

    private int stunFrames;
    private int stunHits;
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
        if (stunFrames > 0 && --stunFrames == 0) stunHits = 0;
    }

    public void interrupt(){
        if (current == null) return;
        current.end(true);
        current = null;
    }

    public void stun(int frames) {
        if (frames <= 0) return;
        interrupt();
        float scale =  STUN_DECAY[Math.min(stunHits, STUN_DECAY.length - 1)];
        stunFrames = Math.max(stunFrames, Math.round(frames * scale));
        stunHits++;
    }

    public void hitstop(int frames) { hitstopFrames = Math.max(hitstopFrames, frames); }

    public boolean isStunned() { return stunFrames > 0; }

    public boolean isNeutral() { return current == null && stunFrames == 0;}

    public boolean canChain() { return stunFrames == 0 && (current == null || current.reached(Action.Phase.RECOVERY)); }

    public Action current() { return current; }
}
