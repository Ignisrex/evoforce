package com.silverignis.visuals;

import com.silverignis.render.WorldRenderer;
import com.silverignis.render.RenderContext;

import java.util.ArrayList;
import java.util.List;

/** Independent submissions. Advance before casts so transfers never tick twice. */
public final class VisualScene {
    private final List<VisualComponent> active = new ArrayList<>();
    private boolean closed;

    public void adopt(VisualComponent component) {
        component.claim(null);
        if (closed) {
            component.cancel();
            return;
        }
        active.add(component);
        component.start();
    }

    public void tick(float delta) {
        // Newly spawned effects can draw now and first advance on the next tick.
        for (int i = 0, n = active.size(); i < n && !closed; i++) active.get(i).tick(delta);
        active.removeIf(VisualComponent::done);
    }

    public void submit(WorldRenderer renderer, RenderContext rc) {
        for (VisualComponent component : active) component.submit(renderer, rc);
    }

    public boolean isClosed() { return closed; }

    public void close() {
        if (closed) return;
        closed = true;
        for (VisualComponent component : active) component.cancel();
        active.clear();
    }
}
