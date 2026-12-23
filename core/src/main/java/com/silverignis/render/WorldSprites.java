package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.render.WorldRenderer.WorldMesh;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** Frame-local textured quads on borrowed world planes. Flush a range per atlas and placement. */
public final class WorldSprites implements Disposable {
    private static final int CAPACITY = 256;
    private final ArrayList<Mesh> pages = new ArrayList<>();
    private final float[] vertices = new float[CAPACITY * 24];
    private final Sprite sprite = new Sprite();
    private final Map<Texture, MeshMaterial> materials = new HashMap<>();
    private final ShaderProgram shader;
    private int page, count, first;
    private Texture texture;

    public WorldSprites() {
        shader = new ShaderProgram(Gdx.files.internal("shaders/mesh/particle.vert"),
            Gdx.files.internal("shaders/mesh/particle.frag"));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(log);
        }
    }

    public ShaderProgram shader() { return shader; }

    public void beginFrame() {
        page = count = first = 0;
        texture = null;
    }

    private MeshMaterial createMaterial(Texture atlas) {
        return new MeshMaterial(shader, MeshState.TRANSLUCENT, program -> {
            atlas.bind(0);
            program.setUniformi("u_texture", 0);
        });
    }

    /** Add a sprite in plane coordinates. The origin is relative to its bottom-left corner. */
    public void add(WorldRenderer renderer, Matrix4 plane, TextureRegion frame, float x, float y,
                    float originX, float originY, float width, float height,
                    float scaleX, float scaleY, float degrees, float color) {
        if (texture != frame.getTexture() || count == CAPACITY) finishLayer(renderer, plane);
        if (count == CAPACITY) {
            upload();
            page++;
            count = first = 0;
        }
        if (page == pages.size()) pages.add(MeshPrimitives.quads(CAPACITY));
        texture = frame.getTexture();
        sprite.setRegion(frame);
        sprite.setBounds(x, y, width, height);
        sprite.setOrigin(originX, originY);
        sprite.setScale(scaleX, scaleY);
        sprite.setRotation(degrees);
        float[] corners = sprite.getVertices();
        int i = count++ * 24;
        for (int k = 0; k < 20; k += 5) {
            vertices[i++] = corners[k];
            vertices[i++] = corners[k + 1];
            vertices[i++] = 0;
            vertices[i++] = color;
            vertices[i++] = corners[k + 3];
            vertices[i++] = corners[k + 4];
        }
    }

    public void finishLayer(WorldRenderer renderer, Matrix4 plane) {
        if (count == first) return;
        MeshMaterial material = materials.get(texture);
        if (material == null) {
            material = createMaterial(texture);
            materials.put(texture, material);
        }
        renderer.submit(new WorldMesh(pages.get(page), material, plane, first * 6, (count - first) * 6));
        first = count;
    }

    public void upload() {
        if (count > 0) pages.get(page).setVertices(vertices, 0, count * 24);
    }

    @Override public void dispose() {
        for (var mesh : pages) mesh.dispose();
        shader.dispose();
    }
}
