package com.silverignis.particles;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static com.silverignis.particles.EmitterSpec.Facing.*;
import static org.junit.jupiter.api.Assertions.*;

class ParticleFrameTest {
    private final ParticleEngine engine = new ParticleEngine();
    private final ParticleFrame frame = new ParticleFrame();
    private final TextureRegion[][] clip = {{new TextureRegion(), new TextureRegion()}};
    private final Vector3 eye = new Vector3(0, 0, 10);
    private final Vector3 forward = new Vector3(0, 0, -1);

    private void collect() {
        frame.collect(engine, eye, forward, Vector3.Y);
    }

    @Test void sortsIndividualParticlesAndKeepsTiesStable() {
        EffectDef.effect().emitter(e -> e.animations(clip).burst(3).speed(0).life(1))
            .build().play(engine, Anchor.at(0, 0, 0), Channel.COMBAT);
        engine.update(.1f);
        var emitter = engine.emitters().first();
        emitter.particle(0).pos.set(1, 0, 3);
        emitter.particle(1).pos.set(2, 0, -1);
        emitter.particle(2).pos.set(3, 0, -1);
        collect();
        assertEquals(2f, frame.get(0).center.x);
        assertEquals(3f, frame.get(1).center.x);
        assertEquals(1f, frame.get(2).center.x);
        frame.collect(engine, eye, new Vector3(0, 0, 1), Vector3.Y);
        assertEquals(1f, frame.get(0).center.x);
        engine.clear(Channel.COMBAT);
        collect();
        assertEquals(0, frame.size());
    }

    @Test void samplesAnimationAndFollowingWithoutAdvancingThePool() {
        Vector3 anchor = new Vector3(1, 2, 3);
        EffectDef.effect().emitter(e -> e.animations(clip).burst(1).speed(0).followAnchor().life(1)
            .offset(0, 1, 0).size(2).rotation(90)).build().play(engine, out -> out.set(anchor), Channel.COMBAT);
        engine.update(.25f);
        collect();
        assertSame(clip[0][0], frame.get(0).region);
        assertTrue(frame.get(0).right.epsilonEquals(Vector3.Y, .001f));
        anchor.x = 5;
        collect();
        assertEquals(new Vector3(5, 3, 3), frame.get(0).center);
        assertEquals(.25f, engine.emitters().first().particle(0).age);
        engine.update(.25f);
        collect();
        assertSame(clip[0][1], frame.get(0).region);
    }

    @Test void worldAxesStayFixedWhenTheCameraTilts() {
        EffectDef.effect()
            .emitter(e -> e.animations(clip).burst(1).speed(0).size(2).facing(WORLD_XZ))
            .emitter(e -> e.animations(clip).burst(1).speed(0).size(2).facing(WORLD_XY))
            .emitter(e -> e.animations(clip).burst(1).speed(0).size(2))
            .build().play(engine, Anchor.at(0, 0, 0), Channel.COMBAT);
        engine.update(.1f);
        var direction = new Vector3(0, -1, -1).nor();
        frame.collect(engine, eye, direction, Vector3.Y);
        assertEquals(-1f, frame.get(0).up.z, .001f);
        assertEquals(1f, frame.get(1).up.y, .001f);
        assertEquals(0f, frame.get(2).up.dot(direction), .001f);
    }

    @Test void stretchUsesPerspectiveMotionAndHasAFiniteStationaryFallback() {
        EffectDef.effect().emitter(e -> e.animations(clip).burst(1).speed(0).size(2).stretch(.5f))
            .build().play(engine, Anchor.at(0, 2, 0), Channel.COMBAT);
        engine.update(.1f);
        collect();
        assertEquals(1f, frame.get(0).right.x, .001f);
        engine.emitters().first().particle(0).vel.set(0, 0, 2);
        collect();
        assertEquals(2f, frame.get(0).right.y, .001f);
        assertEquals(1f, frame.get(0).up.len(), .001f);
    }
}
