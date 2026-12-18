package com.silverignis.animation;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Per-combatant animation and hit feedback: which clip is showing, for how long, and what may
 * interrupt what. It owns no position — where the body *is* belongs to
 * GridMovement, which derives it from the authoritative tile.
 *
 * That separation is deliberate. While this class owned the visual position,
 * the move tween rode the pose clock, so a pose transition refused by priority
 * also refused the position change and stranded the body off its real tile.
 * A pose decision can no longer affect where anything is.
 */
public final class AnimController {

    private static final int FLASH_TICKS = 3;
    private static final int REPEAT_WINDOW = 12;
    private static final float REPEAT_PEAK = 0.18f;
    private static final float HURT_FLASH_PEAK = 0.6f;
    private static final float HURT_MIN = 0.25f;

    private final AnimSet animSet;

    private AnimState current = AnimState.IDLE;
    private boolean hold = false;
    private int flashTicks;
    private int repeatTicks;
    private float flashPeak;
    private boolean hurtHeld = false;
    private float stateTime = 0f;
    private boolean locked = false;

    public AnimController(AnimSet animSet) {
        this.animSet = animSet;
    }

    /** Asserted every tick by the action driver; a repeat request does not restart the clip. */
    public void showAction(AnimState s) { if (current != s) setState(s); }
    /** While true, a finished release clip stays on its last frame. */
    public void holdAction(boolean v) { hold = v; }
    /** While true, HURT stays up past its minimum: the flash still expires. */
    public void holdHurt(boolean v) { hurtHeld = v; }
    /** Jump to the last frame of the current clip: a frozen striker shows the connect pose. */
    public void skipToEnd() { stateTime = Math.max(stateTime, animSet.get(current).duration()); }
    //State entry api
    public void enterHurt() {
        if (current == AnimState.DEATH) return;
        setState(AnimState.HURT);
        // A simultaneous or overlapping hit must not restart an active pulse.
        if (flashTicks == 0) {
            flashPeak = repeatTicks > 0 ? REPEAT_PEAK : HURT_FLASH_PEAK;
            flashTicks = FLASH_TICKS;
        }
        repeatTicks = REPEAT_WINDOW;
    }

    public void enterDeath()  { setState(AnimState.DEATH); }

    private void setState(AnimState s){
        if (!canTransitionTo(s)) return;
        beginState(s);
    }

    private void beginState(AnimState state) {
        current = state;
        stateTime = 0f;
        locked = !state.loops();
    }

    private boolean canTransitionTo(AnimState target) {
        if (current == AnimState.DEATH) return false;
        if (target.priority() >= current.priority()) return true;
        return !locked;
    }

    /** One fixed combat tick. Hitstop freezes the pose, including its minimum hold. */
    public void update(float delta, boolean inHitstop) {
        if (flashTicks > 0) flashTicks--;
        if (repeatTicks > 0) repeatTicks--;
        if (inHitstop) return;

        stateTime += delta;

        if (!locked) return;

        if (current == AnimState.HURT && hurtHeld) return;

        // HURT runs a fixed minimum; everything else runs
        // for exactly its clip length.
        float duration = (current == AnimState.HURT) ? HURT_MIN : animSet.get(current).duration();
        if (stateTime < duration) return;

        if (current == AnimState.DEATH) {
            locked = false;
            return;
        }

        boolean release = current == AnimState.ATTACK_RELEASE || current == AnimState.CAST_RELEASE;
        if (hold && release) return;

        current = AnimState.IDLE;
        stateTime = 0f;
        locked = false;
    }

    //render reads
    public AnimState getState() { return current; }
    /** Size of the current frame relative to an idle frame. Action strips use a larger cell with
     *  the idle box centred in it, so drawing at this scale keeps the body the same size. */
    public float frameScale() {
        return (float) currentFrame().getRegionWidth() / animSet.get(AnimState.IDLE).frame(0f).getRegionWidth();
    }

    public TextureRegion currentFrame() {
        return animSet.get(current).frame(stateTime);
    }

    /** Whiteness of the sprite, 0..1: one flash at the start of HURT that fades out. */
    public float hurtFlash() {
        if (current != AnimState.HURT) return 0f;
        return flashPeak * flashTicks / FLASH_TICKS;
    }

    public float getRenderAlpha() {
        if (current != AnimState.DEATH) return 1f;
        float duration = animSet.get(AnimState.DEATH).duration();
        if (duration <= 0f) return 0f;
        return Math.max(0f, 1f - stateTime / duration);
    }

    public boolean isDeathComplete() {
        return current == AnimState.DEATH && getRenderAlpha() <= 0f;
    }
}
