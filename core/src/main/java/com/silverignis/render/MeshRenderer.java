package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.BufferUtils;

import java.nio.IntBuffer;

import static com.badlogic.gdx.graphics.GL20.*;

/**
 * One non-nested group of world draws. The pass supplies a projection-view matrix and
 * owns the viewport, framebuffer and clears. All GPU resources remain caller-owned.
 * Use try (var draws = renderer.begin(camera.combined, batch)) { ... }.
 */
public final class MeshRenderer implements AutoCloseable {
    private final IntBuffer value = BufferUtils.newIntBuffer(16);
    private final Matrix4 projectionView = new Matrix4();
    private boolean active, blend, depth, cull, write;
    private int depthFunc, face, winding, srcRGB, dstRGB, srcAlpha, dstAlpha, eqRGB, eqAlpha;
    private int program, unit, texture, arrayBuffer, indexBuffer, vao;
    private MeshState applied;
    private ShaderProgram bound;
    private int draws;

    public MeshRenderer begin(Matrix4 camera) {
        return begin(camera, null);
    }

    /** Flush pending sprites before taking GL ownership. Resume sprite submissions after close. */
    public MeshRenderer begin(Matrix4 camera, SpriteBatch batch) {
        if (active) throw new IllegalStateException("Mesh group already active");
        projectionView.set(camera);
        if (batch != null && batch.isDrawing()) batch.flush();
        GL20 gl = Gdx.gl;
        blend = gl.glIsEnabled(GL_BLEND);
        depth = gl.glIsEnabled(GL_DEPTH_TEST);
        cull = gl.glIsEnabled(GL_CULL_FACE);
        write = get(GL_DEPTH_WRITEMASK) != 0;
        depthFunc = get(GL_DEPTH_FUNC);
        face = get(GL_CULL_FACE_MODE);
        winding = get(GL_FRONT_FACE);
        srcRGB = get(GL_BLEND_SRC_RGB);
        dstRGB = get(GL_BLEND_DST_RGB);
        srcAlpha = get(GL_BLEND_SRC_ALPHA);
        dstAlpha = get(GL_BLEND_DST_ALPHA);
        eqRGB = get(GL_BLEND_EQUATION_RGB);
        eqAlpha = get(GL_BLEND_EQUATION_ALPHA);
        program = get(GL_CURRENT_PROGRAM);
        arrayBuffer = get(GL_ARRAY_BUFFER_BINDING);
        indexBuffer = get(GL_ELEMENT_ARRAY_BUFFER_BINDING);
        if (Gdx.gl30 != null) vao = get(com.badlogic.gdx.graphics.GL30.GL_VERTEX_ARRAY_BINDING);
        unit = get(GL_ACTIVE_TEXTURE);
        gl.glActiveTexture(GL_TEXTURE0);
        texture = get(GL_TEXTURE_BINDING_2D);
        applied = null;
        bound = null;
        draws = 0;
        active = true;
        return this;
    }

    private int get(int key) {
        Gdx.gl.glGetIntegerv(key, value);
        return value.get(0);
    }

    public void draw(Mesh mesh, MeshMaterial material, Matrix4 world) {
        draw(mesh, material, world, 0, count(mesh));
    }

    private static int count(Mesh mesh) {
        return mesh.getMaxIndices() > 0 ? mesh.getNumIndices() : mesh.getNumVertices();
    }

    /** Offset and count refer to indices for indexed meshes, otherwise vertices. */
    public void draw(Mesh mesh, MeshMaterial material, Matrix4 world, int offset, int count) {
        if (!active) throw new IllegalStateException("Begin a mesh group before drawing");
        if (offset < 0 || count < 0 || count % 3 != 0 || offset > count(mesh) - count) {
            throw new IllegalArgumentException("Invalid triangle range");
        }
        if (count == 0) return;
        material.validate(mesh.getVertexAttributes());
        if (!material.state().equals(applied)) {
            material.state().apply(Gdx.gl);
            applied = material.state();
        }
        var shader = material.shader();
        if (shader != bound) {
            shader.bind();
            shader.setUniformMatrix("u_projView", projectionView);
            bound = shader;
        }
        shader.setUniformMatrix("u_world", world);
        material.bindings().bind(shader);
        mesh.render(shader, GL_TRIANGLES, offset, count);
        draws++;
    }

    public int drawCalls() { return draws; }

    @Override public void close() {
        if (!active) return;
        GL20 gl = Gdx.gl;
        MeshState.enable(gl, GL_BLEND, blend);
        gl.glBlendEquationSeparate(eqRGB, eqAlpha);
        gl.glBlendFuncSeparate(srcRGB, dstRGB, srcAlpha, dstAlpha);
        MeshState.enable(gl, GL_DEPTH_TEST, depth);
        gl.glDepthFunc(depthFunc);
        gl.glDepthMask(write);
        MeshState.enable(gl, GL_CULL_FACE, cull);
        gl.glCullFace(face);
        gl.glFrontFace(winding);
        gl.glActiveTexture(GL_TEXTURE0);
        gl.glBindTexture(GL_TEXTURE_2D, texture);
        gl.glActiveTexture(unit);
        if (Gdx.gl30 != null) Gdx.gl30.glBindVertexArray(vao);
        gl.glBindBuffer(GL_ARRAY_BUFFER, arrayBuffer);
        gl.glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, indexBuffer);
        gl.glUseProgram(program);
        active = false;
    }
}
