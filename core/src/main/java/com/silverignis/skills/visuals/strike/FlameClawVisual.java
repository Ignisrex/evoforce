package com.silverignis.skills.visuals.strike;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.Vfx;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RibbonGeometry;
import com.silverignis.render.RibbonPlacement;
import com.silverignis.skills.visuals.AbstractSkillVisual;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.VisualClock;
import com.silverignis.skills.visuals.VisualEvent;
import com.silverignis.skills.visuals.VisualState;

public final class FlameClawVisual extends AbstractSkillVisual {
    private static final float CONTACT = 12f;
    private static final float DURATION = 32f;
    private final VisualClock blade = clock(VisualClock.Policy.CONFIRMED_HIT, 60);
    private final VisualClock flicker = clock(VisualClock.Policy.CONTINUE, 60);
    private final Vector3 tip = new Vector3();
    private final RibbonGeometry geometry;
    private final TextureRegion[][] flames;
    private final Vector2 sample = new Vector2();
    private RibbonPlacement world;
    private float endX, z;
    private boolean active;

    public FlameClawVisual(RibbonGeometry geometry, TextureRegion[][] flames) {
        this.geometry = geometry;
        this.flames = flames;
    }

    @Override
    protected void react(VisualEvent event, VisualState state, ParticleEngine engine) {
        switch (event) {
            case VisualEvent.Enter(Phase phase) when phase == Phase.WINDUP -> {
                blade.follow(Phase.WINDUP, 0, CONTACT);
                float step = state.dir * Battlefield.panelFloorWidth();
                float startX = Battlefield.floorX(state.hitTiles.first()) - .48f * step;
                endX = Battlefield.floorX(state.hitTiles.peek());
                z = Battlefield.floorZ(state.row);
                world = new RibbonPlacement(startX, 0f, endX - startX, 1f);
                moveTip(0f);
                play(engine, Vfx.clawWake(state.dir), track(tip));
            }
            case VisualEvent.Enter(Phase phase) when phase == Phase.ACTIVE -> {
                stopEmitters();
                active = true;
            }
            case VisualEvent.Contact contact when contact.result().landed() -> {
                var point = contact.point();
                burst(engine, Vfx.clawContact(), new Vector3(point.x(), point.y(), point.z()));
            }
            default -> {}
        }
    }

    @Override
    protected void update(float delta) {
        if (world != null && !active && !hasEnded()) moveTip(blade.frame() / CONTACT);
    }

    private void moveTip(float progress) {
        world.sample(geometry, 1, MathUtils.clamp(progress, 0f, 1f), sample);
        tip.set(sample.x, sample.y, z);
    }

    @Override
    public void render(RenderContext rc, VisualState state) {
        if (world == null || blade.frame() >= DURATION || (!active && hasEnded())) return;
        float time = blade.frame(rc.alpha);
        float x = rc.project(world.x(), z).x;
        var end = rc.project(endX, z);
        var placement = new RibbonPlacement(x, end.y, end.x - x, rc.depthScale(z));
        ClawFlames.draw(rc.batch, geometry.segments(), flames, placement, time / CONTACT, flicker.seconds(rc.alpha));
        rc.skillShaders.drawClaw(rc.batch, placement, time / DURATION);
    }

    @Override
    public boolean isDone() {
        return hasEnded() && (!active || blade.frame() >= DURATION);
    }
}
