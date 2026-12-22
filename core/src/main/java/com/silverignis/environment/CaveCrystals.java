package com.silverignis.environment;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.model.MeshPart;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import java.util.ArrayList;
import java.util.List;

/** The fan shares one pulse and light, but each prism has its own local axes. */
final class CaveCrystals implements Disposable {
    private record Shard(MeshPart mesh, Matrix4 world) {}

    private static final class Cluster {
        final List<Shard> shards = new ArrayList<>();
        final PointLight light;
        final float intensity;
        final float offset;
        float pulse;

        Cluster(PointLight light, float offset) {
            this.light = light;
            this.intensity = light.intensity;
            this.offset = offset;
        }

        void collect(Matrix4 placement, Node node) {
            Matrix4 world = new Matrix4(placement).mul(node.globalTransform);
            for (var part : node.parts) shards.add(new Shard(part.meshPart, world));
            for (Node child : node.getChildren()) collect(placement, child);
        }

        void update(float seconds) {
            pulse = pulseAt(seconds, offset);
            light.intensity = intensity * (1 + .18f * pulse);
        }
    }

    private final List<Cluster> clusters = new ArrayList<>();
    private final ShaderProgram shader;
    private float time;

    CaveCrystals() {
        var shaders = Gdx.files.internal("models/shaders");
        String fragment = shaders.child("prism.frag").readString("UTF-8")
            .replace("#include <cel>", shaders.child("cel.glsl").readString("UTF-8"));
        shader = new ShaderProgram(shaders.child("prism.vert").readString("UTF-8"), fragment);
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException("Crystal cave prism.vert / prism.frag\n" + log);
        }
    }

    void add(ModelInstance instance, PointLight light) {
        Cluster cluster = new Cluster(light, clusters.size() * 1.8f);
        for (Node node : instance.nodes) cluster.collect(instance.transform, node);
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

    void render(Camera camera, Vector3 lightDirection) {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        shader.bind();
        shader.setUniformMatrix("u_camera", camera.combined);
        shader.setUniformf("u_eye", camera.position);
        shader.setUniformf("u_key", lightDirection);
        for (Cluster cluster : clusters) {
            shader.setUniformf("u_pulse", cluster.pulse);
            for (Shard shard : cluster.shards) {
                shader.setUniformMatrix("u_world", shard.world);
                shard.mesh.render(shader);
            }
        }
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
