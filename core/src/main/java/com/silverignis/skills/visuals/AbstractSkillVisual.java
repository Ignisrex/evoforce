package com.silverignis.skills.visuals;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.silverignis.particles.*;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.WorldRenderer;
import com.silverignis.render.SceneRenderable;
import com.silverignis.visuals.VisualComponent;
import com.silverignis.visuals.VisualGroup;
import com.silverignis.visuals.VisualScene;

public abstract class AbstractSkillVisual implements SkillVisual {

    private final Array<EmitterHandle> handles = new Array<>(false, 4);
    private boolean ended = false;

    // Static so a released group cannot retain the skill director or combat state.
    private static final class PlaybackGroup extends VisualGroup {
        private final Array<VisualClock> clocks;
        private boolean detached;

        PlaybackGroup(RenderLayer layer, float depth, Array<VisualClock> clocks) {
            super(layer, depth);
            this.clocks = clocks;
        }

        @Override protected void update(float delta) {
            if (detached) for (VisualClock clock : clocks) clock.tickDetached(delta);
            super.update(delta);
        }
    }

    private PlaybackGroup group;
    private Array<VisualComponent> pending;
    private boolean transferred;

    /** Queue an independently sorted scene effect. Do not capture the director in it. */
    protected final void spawn(VisualComponent component) {
        if (transferred) throw new IllegalStateException("Cast already transferred");
        if (pending == null) pending = new Array<>();
        pending.add(component);
    }

    protected final VisualGroup compose(float depth) {
        if (group != null || ended) throw new IllegalStateException("Cast already composed or ended");
        group = new PlaybackGroup(layer(), depth, clocks);
        return group;
    }

    @Override public void submit(WorldRenderer renderer, RenderContext rc, VisualState state, SceneRenderable sprite) {
        if (group != null) group.submit(renderer, rc);
        else if (!transferred) SkillVisual.super.submit(renderer, rc, state, sprite);
    }

    @Override public void render(RenderContext rc, VisualState state) {}

    @Override public final void transferTo(VisualScene scene) {
        if (pending != null && pending.size > 0) {
            for (VisualComponent component : pending) scene.adopt(component);
            pending.clear();
        }
        if (!ended || group == null) return;
        transferred = true;
        PlaybackGroup tail = group;
        group = null;
        if (!tail.done()) {
            tail.detached = true;
            scene.adopt(tail);
        }
    }

    @Override public final void cancel() {
        ended = true;
        stopEmitters();
        transferred = true;
        if (pending != null) {
            for (VisualComponent component : pending) component.cancel();
            pending.clear();
        }
        if (group != null) group.cancel();
        group = null;
    }

    private final Array<VisualClock> clocks = new Array<>(false, 2);

    protected final VisualClock clock(VisualClock.Policy policy, float fps) {
        VisualClock clock = new VisualClock(policy, fps);
        clocks.add(clock);
        return clock;
    }

    @Override
    public final void onEvent(VisualEvent event, VisualState state, ParticleEngine engine) {
        if (ended) return;
        if (event == VisualEvent.Lifecycle.END) {
            ended = true;
            stopEmitters();
        }
        for (VisualClock clock : clocks) clock.event(event);
        react(event, state, engine);
        if (ended && group != null) group.release();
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
        if (transferred) return;
        for (VisualClock clock : clocks) clock.tick(delta, state);
        if (group != null) group.tick(delta);
        update(delta);
    }

    protected void update(float delta) {}

    @Override
    public boolean isDone() { return ended && (group == null || group.done()); }

    protected final boolean hasEnded() {return ended; }

    protected final EmitterHandle play(ParticleEngine engine, EffectDef effect, Anchor anchor, Drive drive) {
        EmitterHandle handle = effect.play(engine, anchor, drive, Channel.COMBAT);
        handles.add(handle);
        return handle;
    }

    protected final EmitterHandle play(ParticleEngine engine, EffectDef effect, Anchor anchor) {
        return play(engine, effect, anchor, Drive.FULL);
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
