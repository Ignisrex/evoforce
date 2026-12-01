package com.silverignis.components;

import com.silverignis.animation.ActionPose;
import com.silverignis.skills.FrameData;

public final class Action {

    public enum Phase { STARTUP, ACTIVE, RECOVERY, DONE }

    public static final Action FREE = new Action();

    private final FrameData frames;

    private Phase phase;
    private int frame;
    private boolean interrupted;

    private final ActionPose pose;

    private Action() {
        this.pose = null;
        this.frames = null;
        this.phase = Phase.DONE;
    }

    Action(FrameData frames, ActionPose pose) {
        this.pose = pose;
        this.frames = frames;
        this.phase = frames.startup() > 0? Phase.STARTUP : Phase.ACTIVE;
    }

    public Phase phase()    {return phase; }
    public int frame()  {return frame;}
    public boolean interrupted() { return interrupted; }

    public boolean reached(Phase p) { return phase.compareTo(p) >= 0; }

    public boolean isLastFrameOf(Phase p) {return phase == p && frame == length(p) - 1; }

    public float progress() {
        int length = length(phase);
        return length == 0 ? 1f : (float) frame / length;
    }

    private int length(Phase phase){
        return switch (phase){
            case STARTUP -> frames.startup();
            case ACTIVE -> frames.active();
            case RECOVERY -> frames.recovery();
            case DONE -> 0;
        };
    }

    void step() {
        if (phase == Phase.DONE) return;
        if (++frame < length(phase)) return;
        frame = 0;
        if (phase == Phase.STARTUP) phase = Phase.ACTIVE;
        else if(phase == Phase.ACTIVE && frames.recovery() > 0) phase = Phase.RECOVERY;
        else phase = Phase.DONE;
    }

    void end(boolean interrupted) {
        this.phase = Phase.DONE;
        this.frame = 0;
        this.interrupted = interrupted;
    }

    public ActionPose pose() { return pose; }
}
