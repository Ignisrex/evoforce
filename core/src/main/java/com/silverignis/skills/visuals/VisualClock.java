package com.silverignis.skills.visuals;

import com.badlogic.gdx.math.MathUtils;

/** Per-cast playback in authored frames. Local hitstop durations are simulation ticks. */
public final class VisualClock {
    public enum Policy { CONTINUE, FOLLOW_CASTER, CONFIRMED_HIT, MANUAL }

    private final Policy policy;
    private final float fps;
    private float previous, current;
    private int remainingStop;
    private boolean held;
    private Phase phase;
    private float start, end;

    VisualClock(Policy policy, float fps) {
        if (!(fps > 0) || !Float.isFinite(fps)) throw new IllegalArgumentException("Invalid frame rate");
        this.policy = policy;
        this.fps = fps;
    }

    public float frame() { return current; }
    public float frame(float alpha) { return MathUtils.lerp(previous, current, alpha); }
    public float seconds(float alpha) { return frame(alpha) / fps; }
    public void seekFrame(float frame) { previous = current = frame; }
    public void seekSeconds(float seconds) { seekFrame(seconds * fps); }
    public void hold() { held = true; previous = current; }
    public void resume() { held = false; }

    /** Fit an interval to gameplay. The phase exit snaps to its end marker. */
    public void follow(Phase phase, float startFrame, float endFrame) {
        this.phase = phase;
        start = startFrame;
        end = endFrame;
        seekFrame(start);
    }

    public void playFrom(float frame) {
        phase = null;
        seekFrame(frame);
        resume();
    }

    public void advanceSeconds(float delta) {
        previous = current;
        if (!held) current += delta * fps;
    }

    void event(VisualEvent event) {
        if (policy == Policy.MANUAL) return;
        if (event instanceof VisualEvent.Enter enter && phase != null && phase != enter.phase()) {
            playFrom(end);
        }
        if (policy == Policy.CONFIRMED_HIT && event instanceof VisualEvent.Contact contact
            && contact.result().landed()) {
            remainingStop = Math.max(remainingStop, contact.result().casterStop());
        }
    }

    /** A released tail has no phase or caster. Preserve any remaining local contact hold. */
    void tickDetached(float delta) {
        tick(delta, null, 0f, false);
    }

    void tick(float delta, VisualState state) {
        tick(delta, state.phase, state.phaseProgress, state.casterInHitstop);
    }

    private void tick(float delta, Phase currentPhase, float progress, boolean casterStopped) {
        if (policy == Policy.MANUAL) return;
        boolean stopped = remainingStop > 0 || (policy == Policy.FOLLOW_CASTER && casterStopped);
        if (remainingStop > 0) remainingStop--;
        previous = current;
        if (held || stopped) return;
        if (phase == null || currentPhase == null) current += delta * fps;
        else if (phase == currentPhase) current = MathUtils.lerp(start, end, MathUtils.clamp(progress, 0, 1));
    }
}
