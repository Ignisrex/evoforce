package com.silverignis.render;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.particles.ParticleBatch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;

public final class WorldRenderer {

    private static final Comparator<SceneRenderable> BACK_TO_FRONT =
        (a, b) -> Float.compare(a.depth(), b.depth());

    private final EnumMap<RenderLayer, List<SceneRenderable>> buckets = new EnumMap<>(RenderLayer.class);

    /** Reusable borrowed inputs. Keep them stable from submission through flush. */
    public record WorldMesh(Mesh mesh, MeshMaterial material, Matrix4 world, int offset, int count) {
        /** Resolve a whole mesh's current size at draw time so dynamic uploads can change it. */
        public WorldMesh(Mesh mesh, MeshMaterial material, Matrix4 world) {
            this(mesh, material, world, 0, -1);
        }

        private void draw(MeshRenderer draws) {
            if (count == -1) draws.draw(mesh, material, world);
            else draws.draw(mesh, material, world, offset, count);
        }

        public WorldMesh {
            if (offset < 0 || count < -1 || (count == -1 && offset != 0)) {
                throw new IllegalArgumentException("Invalid world mesh range");
            }
            MeshState state = material.state();
            if (!state.depthTest() || state.depthWrite() != (state.blend() == MeshState.Blend.OPAQUE)) {
                throw new IllegalArgumentException("World meshes test depth and only opaque or cutout draws write it");
            }
        }

        private float depth(Vector3 direction) {
            float[] m = world.val;
            return direction.dot(m[Matrix4.M03], m[Matrix4.M13], m[Matrix4.M23]);
        }
    }

    private final MeshRenderer renderer = new MeshRenderer();
    private final List<WorldMesh> solid = new ArrayList<>();
    private final List<WorldMesh> transparent = new ArrayList<>();
    private final Vector3 forward = new Vector3();
    private final Comparator<WorldMesh> farFirst = (a, b) -> Float.compare(b.depth(forward), a.depth(forward));

    public void submit(WorldMesh instance) {
        (instance.material.state().depthWrite() ? solid : transparent).add(instance);
    }

    /** Keep the environment's authored order before water mist, contours and ground markings. */
    public void drawEnvironment(Camera camera, List<WorldMesh> meshes) {
        if (meshes.isEmpty()) return;
        try (var draws = renderer.begin(camera.combined)) {
            for (WorldMesh mesh : meshes) {
                if (!mesh.material.state().depthWrite()) {
                    throw new IllegalArgumentException("Transparent meshes belong in the sorted world queue");
                }
                mesh.draw(draws);
            }
        }
    }

    /** Arena and combat share the current depth attachment until scene resolve. */
    public void flushMeshes(Camera camera, ParticleBatch particles) {
        if (solid.isEmpty() && transparent.isEmpty() && particles.size() == 0) return;
        try (var draws = renderer.begin(camera.combined)) {
            for (WorldMesh m : solid) m.draw(draws);
            forward.set(camera.direction);
            transparent.sort(farFirst);
            for (WorldMesh m : transparent) {
                particles.drawBehind(draws, m.depth(forward));
                m.draw(draws);
            }
            particles.drawBehind(draws, Float.NEGATIVE_INFINITY);
        } finally {
            solid.clear();
            transparent.clear();
        }
    }

    public WorldRenderer() {
        for(RenderLayer l : RenderLayer.values()){
            buckets.put(l, new ArrayList<>());
        }
    }

    public void submit(SceneRenderable r){
        buckets.get(r.layer()).add(r);
    }

    public void submit(Iterable<? extends SceneRenderable> rs) {
        for (SceneRenderable r : rs) submit(r);
    }

    public void flushGround(RenderContext rc) {
        List<SceneRenderable> ground = buckets.get(RenderLayer.GROUND);
        for (SceneRenderable r : ground) r.render(rc);
        ground.clear();
    }

    public void flush(RenderContext rc) {
        flushGround(rc);

        List<SceneRenderable> billboards = buckets.get(RenderLayer.BILLBOARD);
        billboards.sort(BACK_TO_FRONT);
        for (SceneRenderable r : billboards) r.render(rc);

        for (SceneRenderable r : buckets.get(RenderLayer.OVERLAY)) r.render(rc);

        for (List<SceneRenderable> b : buckets.values()) b.clear();
    }
}
