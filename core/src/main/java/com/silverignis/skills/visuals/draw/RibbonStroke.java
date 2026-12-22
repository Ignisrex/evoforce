package com.silverignis.skills.visuals.draw;

import com.badlogic.gdx.math.Vector2;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.EmissionPath;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RibbonGeometry;
import com.silverignis.render.RibbonPlacement;
import com.silverignis.render.SkillShaders.Ribbon;
import com.silverignis.skills.visuals.VisualClock;
import com.silverignis.skills.visuals.VisualState;
import com.silverignis.visuals.VisualComponent;

/** A directed billboard stroke. Its clock and world placement survive the cast. */
public final class RibbonStroke extends VisualComponent {
    private final Ribbon ribbon;
    private final VisualClock clock;
    private final RibbonPlacement world;
    private final float endX, z, contact, duration;

    public RibbonStroke(Ribbon ribbon, VisualClock clock, float contact, float duration,
                        float startX, float endX, float z) {
        this.ribbon = ribbon;
        this.clock = clock;
        this.contact = contact;
        this.duration = duration;
        this.world = new RibbonPlacement(startX, 0f, endX - startX, 1f);
        this.endX = endX;
        this.z = z;
    }

    /** From an offset on the first tile through the center of the last tile. */
    public static RibbonStroke across(VisualState state, float offset, Ribbon ribbon, VisualClock clock,
                                      float contact, float duration) {
        float step = state.dir * Battlefield.panelFloorWidth();
        float start = Battlefield.floorX(state.hitTiles.first()) + offset * step;
        return new RibbonStroke(ribbon, clock, contact, duration, start,
            Battlefield.floorX(state.hitTiles.peek()), Battlefield.floorZ(state.row));
    }

    @Override public float depth() { return z; }
    public RibbonGeometry geometry() { return ribbon.geometry(); }
    public float sweep(float alpha) { return clock.frame(alpha) / contact; }

    public EmissionPath wake(int lane) {
        Vector2 sample = new Vector2();
        return EmissionPath.sweep((u, out) -> {
            world.sample(geometry(), lane, u, sample);
            out.set(sample.x, sample.y, z);
        }, () -> clock.frame() / contact);
    }

    @Override protected void update(float delta) {
        if (clock.frame() >= duration) finish();
    }

    @Override protected void onRelease() {
        if (clock.frame() < contact) finish();
    }

    public RibbonPlacement placement(RenderContext rc) {
        float x = rc.project(world.x(), z).x;
        var end = rc.project(endX, z);
        return new RibbonPlacement(x, end.y, end.x - x, rc.depthScale(z));
    }

    @Override protected void draw(RenderContext rc) {
        rc.skillShaders.drawRibbon(rc.batch, ribbon, placement(rc), clock.frame(rc.alpha) / duration);
    }
}
