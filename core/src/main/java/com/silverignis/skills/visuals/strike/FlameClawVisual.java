package com.silverignis.skills.visuals.strike;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.assets.GameAssets;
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

public final class FlameClawVisual extends AbstractSkillVisual {
    private static final float CONTACT = 12f;
    private static final float DURATION = 32f;
    private final VisualClock blade = clock(VisualClock.Policy.CONFIRMED_HIT, 60);
    private final VisualClock flicker = clock(VisualClock.Policy.CONTINUE, 60);

    /** Shared definitions only. Every play creates its own emitters. */
    public record Resources(Projection projection, Ribbon ribbon, TextureRegion[][] flames, EffectDef leftWake,
                            EffectDef rightWake, EffectDef contact) {
        public static Resources load(GameAssets assets, Projection projection, Ribbon ribbon) {
            return new Resources(projection, ribbon, assets.fireParticles().tongues(), Vfx.clawWake(assets, -1),
                Vfx.clawWake(assets, 1), Vfx.clawContact(assets));
        }
    }

    private final Resources resources;

    public FlameClawVisual(Resources resources) {
        this.resources = resources;
    }

    @Override
    protected void react(VisualEvent event, VisualState state, ParticleEngine engine) {
        switch (event) {
            case VisualEvent.Enter(Phase phase) when phase == Phase.WINDUP -> {
                if (state.hitTiles.size == 0) return;
                blade.follow(Phase.WINDUP, 0, CONTACT);
                var stroke = RibbonStroke.across(resources.projection, state, -.48f, resources.ribbon, blade, CONTACT, DURATION);
                var group = compose(stroke.depth());
                group.add(stroke, 1);
                group.attach(stroke, new Fire(stroke, resources.flames, flicker), 0);
                group.start();
                play(engine, state.dir < 0 ? resources.leftWake : resources.rightWake, stroke.wake(1));
            }
            case VisualEvent.Contact contact when contact.result().landed() -> {
                var point = contact.point();
                burst(engine, resources.contact, new Vector3(point.x(), point.y(), point.z()));
            }
            default -> {}
        }
    }

    /** Updates after its parent, draws behind it and follows its release. */
    private static final class Fire extends VisualComponent {
        private final RibbonStroke stroke;
        private final TextureRegion[][] clips;
        private final VisualClock flicker;

        Fire(RibbonStroke stroke, TextureRegion[][] clips, VisualClock flicker) {
            this.stroke = stroke;
            this.clips = clips;
            this.flicker = flicker;
        }

        @Override protected void enqueue(WorldRenderer renderer, RenderContext rc) {
            ClawFlames.draw(renderer, rc.sprites, stroke, clips,
                stroke.sweep(rc.alpha), flicker.seconds(rc.alpha));
        }
    }
}
