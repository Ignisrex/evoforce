package com.silverignis.particles;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.render.MeshMaterial;
import com.silverignis.render.MeshRenderer;
import com.silverignis.render.MeshState;

/** One reusable vertex page. Draw ranges preserve particle order across transparent world meshes. */
public final class ParticleBatch implements Disposable {
    static final int CAPACITY = 1024;
    private final ParticleFrame frame = new ParticleFrame();
    private final float[] vertices = new float[CAPACITY * 4 * 6];
    private final Matrix4 identity = new Matrix4();
    private final Mesh mesh;
    private final ShaderProgram shader;
    private final MeshMaterial alpha, additive;
    private Texture texture;
    private int cursor, pageStart, pageEnd, draws;

    public ParticleBatch() {
        shader = new ShaderProgram(Gdx.files.internal("shaders/mesh/particle.vert"),
            Gdx.files.internal("shaders/mesh/particle.frag"));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(log);
        }
        alpha = new MeshMaterial(shader, MeshState.TRANSLUCENT, this::bind);
        additive = new MeshMaterial(shader, new MeshState(MeshState.Blend.ADDITIVE, true, false,
            MeshState.Cull.NONE), this::bind);
        short[] indices = new short[CAPACITY * 6];
        for (int i = 0, v = 0; i < indices.length; v += 4) {
            indices[i++] = (short) v;
            indices[i++] = (short) (v + 1);
            indices[i++] = (short) (v + 2);
            indices[i++] = (short) (v + 2);
            indices[i++] = (short) (v + 3);
            indices[i++] = (short) v;
        }
        mesh = new Mesh(false, CAPACITY * 4, indices.length, VertexAttribute.Position(),
            VertexAttribute.ColorPacked(), VertexAttribute.TexCoords(0)).setIndices(indices);
    }

    private void bind(ShaderProgram program) {
        texture.bind(0);
        program.setUniformi("u_texture", 0);
    }

    public void collect(ParticleEngine engine, Camera camera) {
        cursor = pageEnd = draws = 0;
        texture = null;
        frame.collect(engine, camera.position, camera.direction, camera.up);
    }

    public int size() { return frame.size(); }
    public int drawCalls() { return draws; }

    private void uploadPage() {
        pageStart = cursor;
        pageEnd = Math.min(cursor + CAPACITY, frame.size());
        int floats = 0;
        for (int i = pageStart; i < pageEnd; i++) floats = frame.get(i).write(vertices, floats);
        mesh.setVertices(vertices, 0, floats);
    }

    /** Equal-depth particles follow the mesh. Submit thresholds in descending order. */
    public void drawBehind(MeshRenderer renderer, float depth) {
        while (cursor < frame.size() && frame.get(cursor).depth > depth) {
            if (cursor == pageEnd) uploadPage();
            int start = cursor;
            var first = frame.get(cursor++);
            texture = first.region.getTexture();
            while (cursor < pageEnd) {
                var next = frame.get(cursor);
                if (next.depth <= depth || next.additive != first.additive || next.region.getTexture() != texture) break;
                cursor++;
            }
            renderer.draw(mesh, first.additive ? additive : alpha, identity, (start - pageStart) * 6, (cursor - start) * 6);
            draws++;
        }
    }

    @Override public void dispose() {
        mesh.dispose();
        shader.dispose();
    }
}
