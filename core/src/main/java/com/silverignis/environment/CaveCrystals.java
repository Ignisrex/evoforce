package com.silverignis.environment;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.render.GlbAssets;
import com.silverignis.render.MeshMaterial;
import com.silverignis.render.MeshState;
import com.silverignis.render.WorldRenderer;
import com.silverignis.render.WorldRenderer.WorldMesh;

import java.util.ArrayList;
import java.util.List;

/** The fan shares one pulse and light, but each prism has its own local axes. */
final class CaveCrystals implements Disposable {

    private static final class Cluster {
        final PointLight light;
        final float intensity;
        final float offset;
        float pulse;

        Cluster(PointLight light, float offset) {
            this.light = light;
            this.intensity = light.intensity;
            this.offset = offset;
        }

        void update(float seconds) {
            pulse = pulseAt(seconds, offset);
            light.intensity = intensity * (1 + .18f * pulse);
        }
    }

    private static final MeshState FACETS = new MeshState(MeshState.Blend.OPAQUE, true, true, MeshState.Cull.NONE);
    private final List<WorldMesh> shards = new ArrayList<>();
    private final Vector3 eye = new Vector3();
    private final Vector3 key = new Vector3();
    private final List<Cluster> clusters = new ArrayList<>();
    private final ShaderProgram shader;
    private float time;

    static String fragmentSource(FileHandle shaders) {
        return shaders.child("prism.frag").readString("UTF-8")
            .replace("#include <cel>", shaders.child("cel.glsl").readString("UTF-8"));
    }

    CaveCrystals() {
        var shaders = Gdx.files.internal("models/shaders");
        shader = new ShaderProgram(shaders.child("prism.vert").readString("UTF-8"), fragmentSource(shaders));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException("Crystal cave prism.vert / prism.frag\n" + log);
        }
    }

    void add(ModelInstance instance, PointLight light) {
        Cluster cluster = new Cluster(light, clusters.size() * 1.8f);
        MeshMaterial material = new MeshMaterial(shader, FACETS, program -> {
            program.setUniformf("u_eye", eye);
            program.setUniformf("u_key", key);
            program.setUniformf("u_pulse", cluster.pulse);
        });
        GlbAssets.collectStatic(instance, material, shards);
        cluster.update(time);
        clusters.add(cluster);
    }

    static float pulseAt(float seconds, float offset) {
        float phase = seconds * MathUtils.PI2 / 6f + offset;
        return .8f * MathUtils.sin(phase) + .2f * MathUtils.sin(2 * phase);
    }

    void update(float delta) {
        time = (time + delta) % 6f;
        for (Cluster cluster : clusters) cluster.update(time);
    }

    void render(WorldRenderer renderer, Camera camera, Vector3 lightDirection) {
        eye.set(camera.position);
        key.set(lightDirection);
        renderer.drawEnvironment(camera, shards);
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
