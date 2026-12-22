package com.silverignis.particles;

/** Controls one play of an effect, including all of its layers. */
public final class EmitterHandle {
    private final Emitter[] emitters;

    EmitterHandle(Emitter[] emitters) { this.emitters = emitters; }

    /** Scales emission, motion and animation together. Zero holds playback. */
    public void timeScale(float scale) {
        if (!Float.isFinite(scale) || scale < 0) throw new IllegalArgumentException("Invalid playback speed");
        for (Emitter emitter : emitters) emitter.timeScale(scale);
    }

    public void pause() { timeScale(0); }
    public void resume() { timeScale(1); }

    /** Call after a discontinuous move to prevent a streak across the teleport. */
    public void resetMotion() {
        for (Emitter emitter : emitters) emitter.resetMotion();
    }

    /** Stop spawning. Released particles always drain, even if the effect was paused. */
    public void stop() {
        for (Emitter emitter : emitters) emitter.stop();
    }
}
