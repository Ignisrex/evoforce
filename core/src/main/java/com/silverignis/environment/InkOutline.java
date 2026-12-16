package com.silverignis.environment;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix3;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

import java.util.List;

/** Draw the expanded back faces of closed, smooth meshes behind their opaque surfaces. */
final class InkOutline implements Disposable {
    record Style(Color color, float width) {}

    private final ShaderProgram shader;
    private final Matrix4 world = new Matrix4();
    private final Matrix3 normal = new Matrix3();

    InkOutline() {
        shader = new ShaderProgram(Gdx.files.internal("models/shaders/ink.vert"),
            Gdx.files.internal("models/shaders/ink.frag"));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(log);
        }
    }

    void render(Camera camera, List<ModelInstance> models, Style style) {
        if (models.isEmpty()) return;
        GL20 gl = Gdx.gl;
        gl.glEnable(GL20.GL_DEPTH_TEST);
        gl.glDepthFunc(GL20.GL_LEQUAL);
        gl.glDepthMask(true);
        gl.glDisable(GL20.GL_BLEND);
        gl.glEnable(GL20.GL_CULL_FACE);
        gl.glCullFace(GL20.GL_FRONT);
        try {
            shader.bind();
            shader.setUniformMatrix("u_camera", camera.combined);
            shader.setUniformf("u_width", style.width());
            shader.setUniformf("u_ink", style.color());
            for (ModelInstance model : models) {
                for (Node node : model.nodes) draw(model.transform, node);
            }
        } finally {
            gl.glCullFace(GL20.GL_BACK);
            gl.glDisable(GL20.GL_CULL_FACE);
        }
    }

    private void draw(Matrix4 transform, Node node) {
        if (node.parts.size > 0) {
            world.set(transform).mul(node.globalTransform);
            shader.setUniformMatrix("u_world", world);
            shader.setUniformMatrix("u_normal", normal.set(world).inv().transpose());
            for (var part : node.parts) {
                if (part.enabled) part.meshPart.render(shader);
            }
        }
        for (Node child : node.getChildren()) draw(transform, child);
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
