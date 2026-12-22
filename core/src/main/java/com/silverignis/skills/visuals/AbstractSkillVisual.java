package com.silverignis.skills.visuals;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.silverignis.particles.*;

public abstract class AbstractSkillVisual implements SkillVisual {

    private final Array<EmitterHandle> handles = new Array<>(false, 4);
    private boolean ended = false;

    private final Array<VisualClock> clocks = new Array<>(false, 2);

    protected final VisualClock clock(VisualClock.Policy policy, float fps) {
        VisualClock clock = new VisualClock(policy, fps);
        clocks.add(clock);
        return clock;
    }

    @Override
    public final void onEvent(VisualEvent event, VisualState state, ParticleEngine engine) {
        if (event == VisualEvent.Lifecycle.END) {
            ended = true;
            stopEmitters();
        }
        for (VisualClock clock : clocks) clock.event(event);
        react(event, state, engine);
    }

    /** Adapter for visuals still using the original trigger vocabulary. */
    protected void react(VisualEvent event, VisualState state, ParticleEngine engine) {
        Trigger trigger = switch (event) {
            case VisualEvent.Lifecycle.CAST -> Trigger.CAST;
            case VisualEvent.Lifecycle.END -> Trigger.END;
            case VisualEvent.Enter enter -> enter.phase().trigger;
            case VisualEvent.Impact ignored -> Trigger.IMPACT;
            case VisualEvent.Clash ignored -> Trigger.CLASH;
            default -> null;
        };
        if (trigger != null) react(trigger, state, engine);
    }

    protected void react(Trigger trigger, VisualState state, ParticleEngine engine) {}

    @Override
    public final void tick(float delta, VisualState state) {
        for (VisualClock clock : clocks) clock.tick(delta, state);
        update(delta);
    }

    protected void update(float delta) {}

    @Override
    public boolean isDone() { return ended; }

    protected final boolean hasEnded() {return ended; }

    protected final void play(ParticleEngine engine, EffectDef effect, Anchor anchor, Drive drive){
        handles.add(effect.play(engine, anchor, drive, Channel.COMBAT));
    }

    protected final void play(ParticleEngine engine, EffectDef effect, Anchor anchor) {
        play(engine, effect, anchor, Drive.FULL);
    }

    protected final void burst(ParticleEngine engine, EffectDef effect, Vector3 pos) {
        effect.play(engine, Anchor.at(pos.x, pos.y, pos.z), Channel.COMBAT);
    }

    protected static Anchor track(Vector3 live) {
        return out -> out.set(live);
    }

    protected final void stopEmitters() {
        for (EmitterHandle h : handles) if (h != null) h.stop();
        handles.clear();
    }
}
