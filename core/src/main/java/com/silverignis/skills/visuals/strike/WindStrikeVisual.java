package com.silverignis.skills.visuals.strike;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.assets.GameAssets;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.EffectDef;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.Vfx;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RibbonPlacement.Projection;
import com.silverignis.render.WorldRenderer;
import com.silverignis.render.SkillShaders.Ribbon;
import com.silverignis.skills.visuals.AbstractSkillVisual;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.VisualClock;
import com.silverignis.skills.visuals.VisualEvent;
import com.silverignis.skills.visuals.VisualState;
import com.silverignis.skills.visuals.draw.RibbonStroke;
import com.silverignis.visuals.VisualComponent;

public final class WindStrikeVisual extends AbstractSkillVisual {
    private static final float CONTACT = 10, DURATION = 26;
    private final VisualClock blade = clock(VisualClock.Policy.CONFIRMED_HIT, 60);
    private final VisualClock air = clock(VisualClock.Policy.CONTINUE, 60);
    private final Resources resources;

    public record Resources(Projection projection, Ribbon ribbon, TextureRegion eddy, EffectDef wake, EffectDef left, EffectDef right) {
        public static Resources load(GameAssets assets, Projection projection, Ribbon ribbon) {
            return new Resources(projection, ribbon, new TextureRegion(assets.twirl(2)), Vfx.windWake(assets),
                Vfx.windContact(assets, -1), Vfx.windContact(assets, 1));
        }
    }

    public WindStrikeVisual(Resources resources) { this.resources = resources; }

    @Override protected void react(VisualEvent event, VisualState state, ParticleEngine engine) {
        switch (event) {
            case VisualEvent.Enter(Phase phase) when phase == Phase.WINDUP -> {
                if (state.hitTiles.size == 0) return;
                blade.follow(Phase.WINDUP, 0, CONTACT);
                float x = Battlefield.floorX(state.hitTiles.first());
                float z = Battlefield.floorZ(state.row);
                var stroke = new RibbonStroke(resources.projection, resources.ribbon, blade, CONTACT, DURATION, x, x + state.dir, z);
                var group = compose(z);
                group.add(stroke, 1);
                group.attach(stroke, new Eddy(stroke, air, resources.eddy), 0);
                group.start();
                play(engine, resources.wake, stroke.wake(0));
            }
            case VisualEvent.Contact contact when contact.result().landed() -> {
                var point = contact.point();
                burst(engine, state.dir < 0 ? resources.left : resources.right, new Vector3(point.x(), point.y(), point.z()));
            }
            default -> {}
        }
    }

    /** A compressed spiral rolls upward behind the held cutting edge. */
    private static final class Eddy extends VisualComponent {
        private final RibbonStroke stroke;
        private final VisualClock air;
        private final TextureRegion sprite;

        Eddy(RibbonStroke stroke, VisualClock air, TextureRegion sprite) {
            this.stroke = stroke;
            this.air = air;
            this.sprite = sprite;
        }

        @Override protected void enqueue(WorldRenderer renderer, RenderContext rc) {
            var pose = stroke.placement();
            float sweep = stroke.sweep(rc.alpha);
            float age = air.seconds(rc.alpha);
            float opacity = Math.min(1, sweep * 2) * MathUtils.clamp(1.85f - sweep, 0, 1);
            if (opacity <= 0) return;
            float radius = pose.scale() * (.65f + .4f * Math.min(1, sweep));
            float color = Color.toFloatBits(.36f, 1, .83f, opacity);
            rc.sprites.add(renderer, stroke.plane(), sprite, pose.placeX(-.18f) - radius, pose.placeY(.18f + age * .7f) - radius,
                radius, radius, radius * 2, radius * 2, Math.signum(pose.span()), .36f,
                Math.signum(pose.span()) * (5 + 55 * age), color);
            rc.sprites.finishLayer(renderer, stroke.plane());
        }
    }
}
