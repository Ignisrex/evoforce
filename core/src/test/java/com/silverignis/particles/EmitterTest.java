package com.silverignis.particles;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.systems.FixedStepClock.DT;
import static org.junit.jupiter.api.Assertions.*;

class EmitterTest {
    private static final TextureRegion[][] CLIPS = {{new TextureRegion()}, {new TextureRegion()}};
    private final ParticleEngine engine = new ParticleEngine();

    private static EffectDef trail() {
        return EffectDef.effect().emitter(e -> e.animations(CLIPS).continuous(120).speed(0)
            .life(2).inherit(.5f).teleportDistance(1)).build();
    }

    @Test void velocityIsMeasuredOncePerUpdateAndSharedByAllBirths() {
        for (int fps : new int[]{30, 60, 120}) {
            ParticleEngine particles = new ParticleEngine();
            float dt = 1f / fps;
            Vector3 source = new Vector3(100, 0, 0);
            int[] calls = {0};
            trail().play(particles, out -> {
                calls[0]++;
                out.set(source);
            }, Channel.COMBAT);
            Emitter emitter = particles.emitters().first();
            particles.update(dt);
            assertTrue(emitter.particle(0).vel.isZero());
            int first = emitter.liveCount();
            calls[0] = 0;
            source.y += 6 * dt;
            particles.update(dt);
            assertEquals(1, calls[0]);
            assertEquals(120 / fps, emitter.liveCount() - first);
            for (int i = first; i < emitter.liveCount(); i++) {
                assertEquals(3, emitter.particle(i).vel.y, .0001f);
            }
        }
    }

    @Test void stationaryTicksTeleportAndResumeDoNotInjectVelocity() {
        Vector3 source = new Vector3();
        EmitterHandle handle = trail().play(engine, out -> out.set(source), Channel.COMBAT);
        engine.update(0);
        assertEquals(0, engine.liveCount());
        engine.update(DT);
        Emitter emitter = engine.emitters().first();
        source.x = 5;
        engine.update(DT);
        assertTrue(emitter.particle(2).vel.isZero());
        source.x += .25f;
        handle.resetMotion();
        engine.update(DT);
        assertTrue(emitter.particle(4).vel.isZero());
        float age = emitter.particle(0).age;
        handle.pause();
        source.x += .5f;
        engine.update(1);
        assertEquals(age, emitter.particle(0).age);
        assertEquals(6, engine.liveCount());
        handle.resume();
        engine.update(DT);
        assertTrue(emitter.particle(6).vel.isZero());
        handle.timeScale(.5f);
        engine.update(DT);
        assertEquals(9, engine.liveCount());
        assertEquals(DT * .5f, emitter.particle(8).age);
        handle.pause();
        handle.stop();
        engine.update(3);
        assertEquals(0, engine.emitters().size);
    }

    @Test void twoLayersShareOneCurveAndKeepIndependentCursors() {
        float[] progress = {0};
        var path = EmissionPath.sweep((u, out) -> out.set(u, u * u, 1), () -> progress[0]);
        var effect = EffectDef.effect()
            .emitter(e -> e.animations(CLIPS).continuous(120).speed(0))
            .emitter(e -> e.animations(CLIPS).continuous(60).speed(0)).build();
        effect.play(engine, path, Channel.COMBAT);
        progress[0] = 1;
        engine.update(DT);
        Emitter first = engine.emitters().first();
        assertEquals(.25f, first.particle(0).pos.x);
        assertEquals(.75f, first.particle(1).pos.x);
        assertEquals(.25f * .25f, first.particle(0).pos.y);
        assertEquals(.5f, engine.emitters().get(1).particle(0).pos.x);
        engine.update(DT);
        assertEquals(2, first.liveCount());
        assertEquals(1, engine.emitters().get(1).liveCount());
    }

    @Test void sweepSamplesContactOnceThenDrainsThroughHitstop() {
        float[] progress = {0};
        var path = EmissionPath.sweep((u, out) -> out.set(u, 0, 0), () -> progress[0]);
        var effect = EffectDef.effect().fixedStep()
            .emitter(e -> e.animations(CLIPS).continuous(180).speed(0).life(.5f)).build();
        effect.play(engine, path, Channel.COMBAT);
        for (int i = 0; i <= 8; i++) {
            progress[0] = i / 8f;
            engine.fixedUpdate(DT);
        }
        Emitter emitter = engine.emitters().first();
        assertEquals(24, emitter.liveCount());
        assertTrue(emitter.particle(23).pos.x > .97f);
        float age = emitter.particle(23).age;
        for (int i = 0; i < 15; i++) engine.fixedUpdate(DT);
        assertEquals(24, emitter.liveCount());
        assertEquals(age + 15 * DT, emitter.particle(23).age, .0001f);
        for (int i = 0; i < 20; i++) engine.fixedUpdate(DT);
        assertEquals(0, engine.emitters().size);
    }

    @Test void burstIncludesBothEndsAndReadingAnAnchorDoesNotConsumeSpawns() {
        var path = EmissionPath.burst((u, out) -> out.set(u, 0, 0));
        var effect = EffectDef.effect().emitter(e -> e.animations(CLIPS).burst(3).speed(0)).build();
        path.point(new Vector3());
        effect.play(engine, path, Channel.MENU);
        engine.update(DT);
        Emitter emitter = engine.emitters().first();
        assertEquals(0, emitter.particle(0).pos.x);
        assertEquals(.5f, emitter.particle(1).pos.x);
        assertEquals(1, emitter.particle(2).pos.x);
        assertThrows(IllegalArgumentException.class, () -> trail().play(engine, path, Channel.COMBAT));
    }

    private static List<Float> simulate(int fps) {
        ParticleEngine particles = new ParticleEngine();
        particles.seed(42);
        EffectDef.effect().fixedStep().emitter(e -> e.animations(CLIPS).continuous(120)
            .jitter(.1f, .1f, .1f).wander(.2f).life(2).speed(Val.range(.5f, 2)))
            .build().play(particles, Anchor.rim(0, 0, 0, 1, 1), Channel.COMBAT);
        trail().play(particles, Anchor.region(0, 0, 0, 1, 1, 1), Channel.AMBIENT);
        int ticks = 0;
        for (int frame = 1; frame <= fps; frame++) {
            while (ticks < frame * 60 / fps) {
                particles.fixedUpdate(DT);
                ticks++;
            }
            particles.update(1f / fps);
        }
        particles.clear(Channel.AMBIENT);
        Emitter emitter = particles.emitters().first();
        assertEquals(120, emitter.liveCount());
        List<Float> values = new ArrayList<>();
        for (int i = 0; i < emitter.liveCount(); i++) {
            Particle particle = emitter.particle(i);
            values.add(particle.pos.x);
            values.add(particle.pos.y);
            values.add(particle.pos.z);
            values.add(particle.age);
            values.add((float) particle.texIndex);
        }
        return values;
    }

    @Test void fixedParticlesIgnoreRenderCadenceAndDoNotConsumeGameplayRandomness() {
        var original = MathUtils.random;
        try {
            MathUtils.random = new RandomXS128(99);
            var reference = simulate(60);
            assertEquals(reference, simulate(30));
            assertEquals(reference, simulate(144));
            assertEquals(new RandomXS128(99).nextLong(), MathUtils.random.nextLong());
        } finally {
            MathUtils.random = original;
        }
    }
}
