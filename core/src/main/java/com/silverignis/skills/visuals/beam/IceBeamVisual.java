package com.silverignis.skills.visuals.beam;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.*;
import com.silverignis.render.*;
import com.silverignis.render.WorldRenderer.WorldMesh;
import com.silverignis.skills.visuals.*;
import com.silverignis.systems.combat.ContactResult;
import com.silverignis.systems.FixedStepClock;

import java.util.ArrayList;

/** Blender lance and rotating fins with a short independent fracture at each contact. */
public final class IceBeamVisual extends AbstractSkillVisual {
    private enum Layer { STREAM, FOCUS, FINS, FRACTURE, GATHER, STREAKS, ORB }
    private static final MeshState ORB_SURFACE =
        new MeshState(MeshState.Blend.ALPHA, true, false, MeshState.Cull.BACK);
    private EffectDef spray;
    private final BeamMotion motion = new BeamMotion();
    private WorldMesh orb, stream, focus, fins, gather, streaks;
    private final ArrayList<Impact> impacts = new ArrayList<>();

    private static final class Impact {
        final Matrix4 world = new Matrix4();
        final Vector3 point = new Vector3();
        static final float DURATION = .16f;
        float age;
        WorldMesh mesh;
    }

    @Override protected void update(float delta) {
        for (int i = impacts.size() - 1; i >= 0; i--) {
            Impact hit = impacts.get(i);
            hit.age += delta;
            if (hit.age >= Impact.DURATION) impacts.remove(i);
        }
    }

    @Override
    protected void react(VisualEvent event, VisualState state, ParticleEngine engine) {
        if (event instanceof VisualEvent.Enter enter && enter.phase() == Phase.WINDUP && state.startupFrames > 0) {
            Vector3 origin = BeamMotion.origin(state, new Vector3());
            float gatherTime = state.startupFrames * FixedStepClock.DT * .62f;
            burst(engine, Vfx.beamGather(SkillVisuals.assets, gatherTime, state.dir), origin);
        }
        if (event instanceof VisualEvent.Enter enter && enter.phase() == Phase.ACTIVE) {
            int tiles = (state.farCol - state.nearCol) * state.dir + 1;
            if (tiles > 0) {
                Drive pressure = () -> state.casterInHitstop || state.phaseProgress >= .9f ? 0f
                    : Math.min(1f, state.phaseProgress * 12f);
                for (int side = -1; side <= 1; side += 2) {
                    play(engine, Vfx.beamShear(SkillVisuals.assets, state.dir, side, tiles),
                        BeamMotion.edge(state, side), pressure);
                }
            }
        }
        if (event instanceof VisualEvent.Enter enter && enter.phase() == Phase.RECOVERY) {
            stopEmitters();
            int tiles = (state.farCol - state.nearCol) * state.dir + 1;
            if (tiles > 0) {
                Vector3 start = BeamMotion.origin(state, new Vector3());
                float length = BeamMotion.span(state, start);
                var path = EmissionPath.burst((u, out) -> out.set(start).add(u * length, 0, 0));
                Vfx.beamTrail(SkillVisuals.assets, state.dir, tiles).play(engine, path, Channel.COMBAT);
            }
        }
        if (!(event instanceof VisualEvent.Contact contact)) return;
        var outcome = contact.result().outcome();
        if (outcome != ContactResult.Outcome.HIT && outcome != ContactResult.Outcome.BLOCK) return;
        if (spray == null) spray = Vfx.iceBeamContact(SkillVisuals.assets, state.dir);
        var point = contact.point();
        Impact hit = new Impact();
        hit.point.set(point.x() - state.dir * .22f, CombatSpace.beamHeight(), point.z() + .12f);
        impacts.add(hit);
        burst(engine, spray, hit.point);
    }

    @Override
    public void submit(WorldRenderer renderer, RenderContext rc, VisualState state, SceneRenderable sprite) {
        if (hasEnded() || state.phase == null) return;
        boolean active = motion.sample(state, rc.alpha);
        var resources = rc.skillShaders;
        if (stream == null || stream.material().shader() != resources.iceBeam()) {
            stream = layer(resources, resources.beamMesh("Lance"), Layer.STREAM, motion.core, null);
            focus = layer(resources, resources.effectPlane(), Layer.FOCUS, motion.focus, null);
            orb = layer(resources, resources.beamMesh("Orb"), Layer.ORB, motion.orb, null);
            gather = layer(resources, resources.beamMesh("Gather"), Layer.GATHER, motion.gather, null);
            streaks = layer(resources, resources.beamMesh("Fins"), Layer.STREAKS, motion.streaks, null);
            fins = layer(resources, resources.beamMesh("Fins"), Layer.FINS, motion.fins, null);
        }
        if (rc.drawRoots && active) renderer.submit(stream);
        if (rc.drawAttachments && active) {
            renderer.submit(fins);
            renderer.submit(streaks);
        }
        if (rc.drawAttachments && state.phase == Phase.WINDUP && motion.charge < .6f) {
            renderer.submit(gather);
        }
        for (int i = 0; i < impacts.size(); i++) {
            Impact hit = impacts.get(i);
            if (hit.mesh == null || hit.mesh.material().shader() != resources.iceBeam()) {
                hit.mesh = layer(resources, resources.beamMesh("Fracture"), Layer.FRACTURE, hit.world, hit);
            }
            float remaining = Math.max(0, 1 - hit.age * 11);
            float size = .24f + .65f * (1 - remaining * remaining);
            hit.world.setToTranslation(hit.point).scale(state.dir * size * .54f, size, size);
            if (rc.drawRoots) renderer.submit(hit.mesh);
        }
        if (rc.drawRoots && motion.ball > 0) renderer.submit(orb);
        if (rc.drawRoots && motion.charge > 0 && motion.ball < .16f) {
            rc.faceCamera(motion.focus, motion.origin);
            float size = Battlefield.panelFloorWidth() * .72f;
            motion.focus.scale(state.dir * 2 * size, size, 1).translate(-.5f, 0, 0);
            renderer.submit(focus);
        }
    }

    private WorldMesh layer(SkillShaders resources, Mesh mesh, Layer layer, Matrix4 world, Impact hit) {
        var raster = layer == Layer.ORB ? ORB_SURFACE : MeshState.TRANSLUCENT;
        var material = new MeshMaterial(resources.iceBeam(), raster, program -> {
            program.setUniformf("u_layer", (float) layer.ordinal());
            program.setUniformf("u_age", motion.age);
            program.setUniformf("u_beam", motion.tiles, motion.flow, motion.opacity);
            program.setUniformf("u_light", motion.charge, hit == null ? 0f : hit.age / Impact.DURATION);
        });
        return new WorldMesh(mesh, material, world);
    }
}
