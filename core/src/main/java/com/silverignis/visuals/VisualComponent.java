package com.silverignis.visuals;

import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.SceneRenderable;
import com.silverignis.render.WorldRenderer;

/** One lifetime with a single update owner. No combat or asset ownership. */
public abstract class VisualComponent implements SceneRenderable {
    private enum State { READY, PLAYING, RELEASING, DONE }
    private State state = State.READY;
    private boolean owned;
    private VisualGroup group;

    final void claim(VisualGroup group) {
        if (owned || done()) throw new IllegalStateException("Visual already owned or finished");
        owned = true;
        this.group = group;
    }

    public final void start() {
        if (state != State.READY) return;
        state = State.PLAYING;
        onStart();
    }

    public final void tick(float delta) {
        if (state == State.PLAYING || state == State.RELEASING) update(delta);
    }

    public final void release() {
        if (state == State.READY) cancel();
        if (state != State.PLAYING) return;
        state = State.RELEASING;
        onRelease();
    }

    public final void cancel() { finish(); }
    public final boolean done() { return state == State.DONE; }

    protected final void finish() {
        if (done()) return;
        state = State.DONE;
        onEnd();
    }

    protected void onStart() {}
    protected void update(float delta) {}
    protected void onRelease() { finish(); }
    protected void onEnd() {}

    public final void submit(WorldRenderer renderer, RenderContext rc) {
        if (state == State.PLAYING || state == State.RELEASING) enqueue(renderer, rc);
    }

    protected void enqueue(WorldRenderer renderer, RenderContext rc) { renderer.submit(this); }

    @Override public float depth() { return group == null ? 0 : group.depth(); }
    @Override public RenderLayer layer() { return group == null ? RenderLayer.BILLBOARD : group.layer(); }
    @Override public final void render(RenderContext rc) {
        if (state == State.PLAYING || state == State.RELEASING) draw(rc);
    }

    protected void draw(RenderContext rc) {}
}
