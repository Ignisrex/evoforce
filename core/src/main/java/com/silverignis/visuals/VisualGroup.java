package com.silverignis.visuals;

import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A single sorted submission. Register dependencies first and choose draw order separately. */
public class VisualGroup extends VisualComponent {
    private record Part(VisualComponent component, int order, boolean automatic) {}
    private final List<Part> parts = new ArrayList<>();
    private final List<Part> drawing = new ArrayList<>();
    private final RenderLayer layer;
    private final float depth;
    private boolean started;

    public VisualGroup(RenderLayer layer, float depth) {
        this.layer = layer;
        this.depth = depth;
    }

    public void add(VisualComponent component, int order) { add(component, order, true); }
    public void addManual(VisualComponent component, int order) { add(component, order, false); }

    private void add(VisualComponent component, int order, boolean automatic) {
        if (started || done() || component == this) throw new IllegalStateException("Invalid group composition");
        component.claim();
        parts.add(new Part(component, order, automatic));
    }

    @Override public float depth() { return depth; }
    @Override public RenderLayer layer() { return layer; }

    @Override protected void onStart() {
        started = true;
        drawing.addAll(parts);
        drawing.sort(Comparator.comparingInt(Part::order));
        for (Part part : parts) part.component.start();
        prune();
    }

    @Override protected void update(float delta) {
        for (Part part : parts) if (part.automatic) part.component.tick(delta);
        prune();
    }

    @Override protected void draw(RenderContext rc) {
        for (Part part : drawing) part.component.render(rc);
    }

    @Override protected void onRelease() {
        for (Part part : parts) part.component.release();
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
