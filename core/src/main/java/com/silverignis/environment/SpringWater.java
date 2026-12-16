package com.silverignis.environment;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.MeshPart;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Disposable;

import java.util.List;

/** Opaque, depth-tested spring surface. Only the shader clock changes per frame. */
final class SpringWater implements Disposable {
    private final ShaderProgram shader;
    private final MeshPart surface;
    private final Matrix4 world;
    private final Texture basin;
    private final float left, back, span;
    private final Vector2 fan, prism;
    private float time;

    SpringWater(ModelInstance water, List<ModelInstance> stone, Vector2 fan, Vector2 prism) {
        this.fan = fan;
        this.prism = prism;
        var node = water.nodes.first();
        if (water.nodes.size != 1 || node.parts.size != 1 || node.hasChildren()) {
            throw new IllegalArgumentException("Expected a single spring surface");
        }
        surface = node.parts.first().meshPart;
        world = new Matrix4(water.transform).mul(node.globalTransform);
        PoolBasin map = new PoolBasin(water.calculateBoundingBox(new BoundingBox()).mul(water.transform));
        for (ModelInstance instance : stone) map.visit(instance);
        left = map.left;
        back = map.back;
        span = map.span;
        shader = new ShaderProgram(Gdx.files.internal("models/shaders/spring.vert"),
            Gdx.files.internal("models/shaders/spring.frag"));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(log);
        }
        Pixmap pixels = new Pixmap(PoolBasin.SIZE, PoolBasin.SIZE, Pixmap.Format.RGBA8888);
        try {
            for (int i = 0; i < map.depth.length; i++) {
                int red = Math.round(map.depth[i] * 255);
                int green = Math.round(map.shore[i] * 255);
                pixels.drawPixel(i % PoolBasin.SIZE, i / PoolBasin.SIZE, red << 24 | green << 16 | 255);
            }
            basin = new Texture(pixels);
            basin.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        } finally {
            pixels.dispose();
        }
    }

    void update(float delta) {
        time = (time + delta) % 24f;
    }

    float phase() {
        return time * MathUtils.PI2 / 24f;
    }

    void render(Camera camera) {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        basin.bind(0);
        shader.bind();
        shader.setUniformMatrix("u_world", world);
        shader.setUniformMatrix("u_camera", camera.combined);
        shader.setUniformi("u_basin", 0);
        shader.setUniformf("u_map", left, back, span);
        shader.setUniformf("u_phase", phase());
        shader.setUniformf("u_fan", fan);
        shader.setUniformf("u_prism", prism);
        surface.render(shader);
    }

    @Override
    public void dispose() {
        basin.dispose();
        shader.dispose();
    }
}
