package com.silverignis.environment;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.FloatArray;

/** Static billboard anchors. The shader moves the air on the spring clock. */
final class CaveAir implements Disposable {
    private static final int[] CORNERS = {0, 1, 2, 2, 1, 3};
    private final Mesh mesh;
    private final ShaderProgram shader;

    CaveAir(ModelInstance water, Vector2 fan, Vector2 prism) {
        BoundingBox pool = water.calculateBoundingBox(new BoundingBox()).mul(water.transform);
        FloatArray vertices = new FloatArray();
        // Negative IDs are low banks of mist, ordered from far to near.
        for (int i = 0; i < 3; i++) {
            quad(vertices, pool.getCenterX(), pool.max.y + .5f,
                pool.getCenterZ() + i * .94f, -1 - i, 1f);
        }
        for (int i = 0; i < 13; i++) quad(vertices, fan.x, .22f, fan.y, i, 1f);
        for (int i = 0; i < 8; i++) quad(vertices, prism.x, .14f, prism.y, i + 13, .68f);

        shader = new ShaderProgram(Gdx.files.internal("models/shaders/air.vert"),
            Gdx.files.internal("models/shaders/air.frag"));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(log);
        }
        mesh = new Mesh(true, vertices.size / 7, 0, VertexAttribute.Position(),
            new VertexAttribute(Usage.Generic, 4, "a_effect"));
        mesh.setVertices(vertices.items, 0, vertices.size);
    }

    private static void quad(FloatArray vertices, float x, float y, float z, int id, float spread) {
        for (int corner : CORNERS) {
            vertices.add(x, y, z);
            vertices.add((corner & 1) * 2 - 1, (corner & 2) - 1, id, spread);
        }
    }

    void render(Camera camera, float phase) {
        GL20 gl = Gdx.gl;
        gl.glEnable(GL20.GL_DEPTH_TEST);
        gl.glDepthMask(false);
        gl.glDisable(GL20.GL_CULL_FACE);
        gl.glEnable(GL20.GL_BLEND);
        gl.glBlendFuncSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA,
            GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        try {
            shader.bind();
            shader.setUniformMatrix("u_view", camera.view);
            shader.setUniformMatrix("u_projection", camera.projection);
            shader.setUniformf("u_phase", phase);
            mesh.render(shader, GL20.GL_TRIANGLES);
        } finally {
            gl.glDepthMask(true);
            gl.glDisable(GL20.GL_BLEND);
        }
    }

    @Override
    public void dispose() {
        mesh.dispose();
        shader.dispose();
    }
}
