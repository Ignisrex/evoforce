package com.silverignis.skills.visuals.draw;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.silverignis.render.MeshMaterial;
import com.silverignis.render.MeshState;
import com.silverignis.render.WorldRenderer;
import com.silverignis.render.WorldRenderer.WorldMesh;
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
    private static final MeshState STATE = new MeshState(MeshState.Blend.PREMULTIPLIED, true, false, MeshState.Cull.NONE);
    private final RibbonPlacement placement;
    private final Matrix4 plane, blade;
    private final float z, contact, duration;
    private WorldMesh draw;
    private float time;

    public RibbonStroke(RibbonPlacement.Projection projection, Ribbon ribbon, VisualClock clock, float contact, float duration,
                        float startX, float endX, float z) {
        this.ribbon = ribbon;
        this.clock = clock;
        this.contact = contact;
        this.duration = duration;
        plane = new Matrix4();
        placement = projection.place(plane, startX, endX, z, ribbon.geometry().bounds().minY());
        blade = new Matrix4(plane).scale(placement.span(), 1, 1);
        this.z = z;
    }

    /** From an offset on the first tile through the center of the last tile. */
    public static RibbonStroke across(RibbonPlacement.Projection projection, VisualState state, float offset, Ribbon ribbon, VisualClock clock,
                                      float contact, float duration) {
        float step = state.dir * Battlefield.panelFloorWidth();
        float start = Battlefield.floorX(state.hitTiles.first()) + offset * step;
        return new RibbonStroke(projection, ribbon, clock, contact, duration, start,
            Battlefield.floorX(state.hitTiles.peek()), Battlefield.floorZ(state.row));
    }

    @Override public float depth() { return z; }
    public RibbonGeometry geometry() { return ribbon.geometry(); }
    public float sweep(float alpha) { return clock.frame(alpha) / contact; }

    public EmissionPath wake(int lane) {
        Vector2 sample = new Vector2();
        return EmissionPath.sweep((u, out) -> {
            placement.sample(geometry(), lane, u, sample);
            out.set(sample.x, sample.y, 0).mul(plane);
        }, () -> clock.frame() / contact);
    }

    @Override protected void update(float delta) {
        if (clock.frame() >= duration) finish();
    }

    @Override protected void onRelease() {
        if (clock.frame() < contact) finish();
    }

    public RibbonPlacement placement() { return placement; }
    public Matrix4 plane() { return plane; }

    @Override protected void enqueue(WorldRenderer renderer, RenderContext rc) {
        time = clock.frame(rc.alpha) / duration;
        var shader = rc.skillShaders.ribbonProgram(ribbon);
        if (draw == null || draw.material().shader() != shader) {
            var texture = rc.skillShaders.pixel();
            draw = new WorldMesh(ribbon.mesh(), new MeshMaterial(shader, STATE, program -> {
                texture.bind(0);
                program.setUniformi("u_texture", 0);
                program.setUniformf("u_time", time);
            }), blade);
        }
        renderer.submit(draw);
    }
}
