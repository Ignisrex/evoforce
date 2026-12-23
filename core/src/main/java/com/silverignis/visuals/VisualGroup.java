package com.silverignis.visuals;

import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.WorldRenderer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Submit components in authored order. Equal-depth submissions retain that order. Register dependencies first and choose draw order separately. */
public class VisualGroup extends VisualComponent {
    private record Part(VisualComponent component, int order, boolean automatic, VisualComponent parent) {}
    private final List<Part> parts = new ArrayList<>();
    private final List<Part> drawing = new ArrayList<>();
    private final RenderLayer layer;
    private final float depth;
    private boolean started;

    public VisualGroup(RenderLayer layer, float depth) {
        this.layer = layer;
        this.depth = depth;
    }

    public void add(VisualComponent component, int order) { add(component, order, true, null); }
    public void addManual(VisualComponent component, int order) { add(component, order, false, null); }

    /** An attachment follows its parent's tail and ends the moment its parent finishes. */
    public void attach(VisualComponent parent, VisualComponent child, int order) {
        if (parts.stream().noneMatch(part -> part.component == parent)) {
            throw new IllegalArgumentException("Register the parent first");
        }
        add(child, order, true, parent);
    }

    private void add(VisualComponent component, int order, boolean automatic, VisualComponent parent) {
        if (started || done() || component == this) throw new IllegalStateException("Invalid group composition");
        component.claim(this);
        parts.add(new Part(component, order, automatic, parent));
    }

    @Override public float depth() { return depth; }
    @Override public RenderLayer layer() { return layer; }

    @Override protected void onStart() {
        started = true;
        drawing.addAll(parts);
        drawing.sort(Comparator.comparingInt(Part::order));
        for (Part part : parts) {
            if (part.parent != null && part.parent.done()) part.component.cancel();
            else part.component.start();
        }
        prune();
    }

    @Override protected void update(float delta) {
        for (Part part : parts) {
            if (part.parent != null && part.parent.done()) part.component.cancel();
            else if (part.automatic) part.component.tick(delta);
        }
        prune();
    }

    @Override protected void enqueue(WorldRenderer renderer, RenderContext rc) {
        for (Part part : drawing) {
            if (rc == null || (part.parent == null ? rc.drawRoots : rc.drawAttachments)) part.component.submit(renderer, rc);
        }
    }

    @Override protected void onRelease() {
        for (Part part : parts) {
            if (part.parent == null) part.component.release();
            else if (part.parent.done()) part.component.cancel();
        }
        prune();
    }

    private void prune() {
        parts.removeIf(part -> part.component.done());
        drawing.removeIf(part -> part.component.done());
        if (parts.isEmpty()) finish();
    }

    @Override protected void onEnd() {
        for (Part part : parts) part.component.cancel();
    }
}
