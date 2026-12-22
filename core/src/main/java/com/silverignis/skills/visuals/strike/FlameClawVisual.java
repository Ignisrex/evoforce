package com.silverignis.skills.visuals.strike;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.assets.GameAssets;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.EffectDef;
import com.silverignis.particles.EmissionPath;
import com.silverignis.visuals.VisualComponent;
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
    /** Shared definitions only. Every play creates its own emitters. */
    public record Resources(RibbonGeometry geometry, TextureRegion[][] flames, EffectDef leftWake,
                            EffectDef rightWake, EffectDef contact) {
        public static Resources load(GameAssets assets, RibbonGeometry geometry) {
            return new Resources(geometry, assets.fireParticles().tongues(), Vfx.clawWake(assets, -1),
                Vfx.clawWake(assets, 1), Vfx.clawContact(assets));
        }
    }

    private final Resources resources;
    private Stroke stroke;

    public FlameClawVisual(Resources resources) {
        this.resources = resources;
    }

    @Override
    protected void react(VisualEvent event, VisualState state, ParticleEngine engine) {
        switch (event) {
            case VisualEvent.Enter(Phase phase) when phase == Phase.WINDUP -> {
                blade.follow(Phase.WINDUP, 0, CONTACT);
                float step = state.dir * Battlefield.panelFloorWidth();
                float startX = Battlefield.floorX(state.hitTiles.first()) - .48f * step;
                float endX = Battlefield.floorX(state.hitTiles.peek());
                float z = Battlefield.floorZ(state.row);
                stroke = new Stroke(resources.geometry, blade, startX, endX, z);
                var group = compose(z);
                group.add(stroke, 1);
                group.add(new Fire(stroke, resources.flames, flicker), 0);
                group.start();
                play(engine, state.dir < 0 ? resources.leftWake : resources.rightWake, stroke.wake());
            }
            case VisualEvent.Enter(Phase phase) when phase == Phase.ACTIVE -> {
                // The wake samples the final interval on this tick and stops at the marker.
                stroke.active = true;
            }
            case VisualEvent.Contact contact when contact.result().landed() -> {
                var point = contact.point();
                burst(engine, resources.contact, new Vector3(point.x(), point.y(), point.z()));
            }
            default -> {}
        }
    }

    /** Owns the wake anchor and the pose sampled by both layers. */
    private static final class Stroke extends VisualComponent {
        private final RibbonGeometry geometry;
        private final VisualClock blade;
        private final RibbonPlacement world;
        private final float endX, z;
        private final Vector2 sample = new Vector2();
        private boolean active;

        Stroke(RibbonGeometry geometry, VisualClock blade, float startX, float endX, float z) {
            this.geometry = geometry;
            this.blade = blade;
            this.world = new RibbonPlacement(startX, 0f, endX - startX, 1f);
            this.endX = endX;
            this.z = z;
        }

        EmissionPath wake() {
            return EmissionPath.sweep((u, out) -> {
                world.sample(geometry, 1, u, sample);
                out.set(sample.x, sample.y, z);
            }, () -> blade.frame() / CONTACT);
        }

        @Override protected void update(float delta) {
            if (blade.frame() >= DURATION) finish();
        }

        @Override protected void onRelease() {
            if (!active) finish();
        }

        RibbonPlacement placement(RenderContext rc) {
            float x = rc.project(world.x(), z).x;
            var end = rc.project(endX, z);
            return new RibbonPlacement(x, end.y, end.x - x, rc.depthScale(z));
        }

        @Override protected void draw(RenderContext rc) {
            rc.skillShaders.drawClaw(rc.batch, placement(rc), blade.frame(rc.alpha) / DURATION);
        }
    }

    /** Updates after its parent, draws behind it and follows its release. */
    private static final class Fire extends VisualComponent {
        private final Stroke stroke;
        private final TextureRegion[][] clips;
        private final VisualClock flicker;

        Fire(Stroke stroke, TextureRegion[][] clips, VisualClock flicker) {
            this.stroke = stroke;
            this.clips = clips;
            this.flicker = flicker;
        }

        @Override protected void update(float delta) {
            if (stroke.done()) finish();
        }

        @Override protected void onRelease() { update(0); }

        @Override protected void draw(RenderContext rc) {
            ClawFlames.draw(rc.batch, stroke.geometry.segments(), clips, stroke.placement(rc),
                stroke.blade.frame(rc.alpha) / CONTACT, flicker.seconds(rc.alpha));
        }
    }
}
