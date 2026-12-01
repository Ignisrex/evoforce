package com.silverignis.components;

import com.silverignis.animation.ActionPose;
import com.silverignis.skills.FrameData;

public final class ActionController {

    private Action current;

    public Action begin(FrameData frames) {
        return begin(frames, ActionPose.ATTACK);
    }

    public Action begin(FrameData frames, ActionPose pose) {
        if (current != null) current.end(false);
        current = new Action(frames, pose);
        return current;
    }


    public void advance() {
        if (current == null) return;
        current.step();
        if (current.phase() == Action.Phase.DONE) current = null;
    }

    public void interrupt(){
        if (current == null) return;
        current.end(true);
        current = null;
    }

    public boolean isNeutral() { return current == null; }

    public boolean canChain() { return current == null || current.reached(Action.Phase.RECOVERY); }

    public Action current() { return current; }
}
