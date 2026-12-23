package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Owns skill programs, the shared effect plane and static ribbon meshes.
 * The pixel texture is borrowed from GeneratedAssets. */
public final class SkillShaders implements Disposable {

    private static final List<String> SHAPES = List.of("flame_claw", "wind_strike");
    private static final List<String> MATERIALS = List.of("flame_claw", "wind_strike");
    private static final String[] IDS = { "dark_blast", "wind_slash", "shield", "frost_trap", "freeze_shell" };

    private final Map<String, ShaderProgram> programs = new HashMap<>();
    private final Texture pixel;
    private final Mesh plane = new Mesh(true, 4, 6, VertexAttribute.Position(),
        VertexAttribute.TexCoords(0))
        .setVertices(new float[]{0,-1,0,0,0, 1,-1,0,1,0, 1,1,0,1,1, 0,1,0,0,1})
        .setIndices(new short[]{0,1,2,2,3,0});
    private final GlbAssets models = new GlbAssets();
    private final ModelInstance beam =
        models.place("skills/meshes/ice_beam.glb", new Matrix4());

    /** Each authored part has one primitive and an identity node transform. */
    public Mesh beamMesh(String name) {
        return beam.getNode(name).parts.first().meshPart.mesh;
    }

    private final Mesh barrier = GuardGeometry.create();
    private final ShaderProgram glass = meshProgram("skills/shaders/guard.vert", "guard");
    private final ShaderProgram parry = meshProgram("shaders/mesh/textured.vert", "parry");
    private ShaderProgram iceBeam = beamProgram();

    public Mesh barrier() { return barrier; }
    public ShaderProgram glass() { return glass; }
    public ShaderProgram parry() { return parry; }

    /** Local X spans 0..1, Y spans -1..1, UV spans the full rectangle. */
    public Mesh effectPlane() { return plane; }
    public ShaderProgram iceBeam() { return iceBeam; }

    private static ShaderProgram beamProgram() {
        return meshProgram("skills/shaders/ice_beam.vert", "ice_beam");
    }

    private static ShaderProgram meshProgram(String vertex, String name) {
        ShaderProgram shader = new ShaderProgram(Gdx.files.internal(vertex),
            Gdx.files.internal("skills/shaders/" + name + ".frag"));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(log);
        }
        return shader;
    }
    /** Shared CPU geometry and its selected material, borrowed by a cast. */
    public record Ribbon(RibbonGeometry geometry, Mesh mesh, String material) {}

    private final Map<String, RibbonGeometry> shapes = new HashMap<>();
    private final Map<RibbonGeometry, Mesh> meshes = new HashMap<>();
    private final Map<String, ShaderProgram> materials = new HashMap<>();

    /** Pair compatible position/UV/lane geometry with any registered ribbon material. */
    public Ribbon ribbon(String shape, String material) {
        RibbonGeometry geometry = shapes.get(shape);
        if (geometry == null || !MATERIALS.contains(material)) {
            throw new IllegalArgumentException("Unknown ribbon " + shape + " / " + material);
        }
        return new Ribbon(geometry, meshes.get(geometry), material);
    }

    public ShaderProgram ribbonProgram(Ribbon ribbon) { return materials.get(ribbon.material()); }
    public Texture pixel() { return pixel; }

    public SkillShaders(Texture pixel) {
        this.pixel = pixel;
        for (String id : IDS) programs.put(id, batchShader("skills/shaders/" + id + ".frag"));
        for (String name : SHAPES) {
            var geometry = RibbonGeometry.decode(Gdx.files.internal("skills/meshes/" + name + ".quads").readBytes());
            shapes.put(name, geometry);
            meshes.put(geometry, MeshPrimitives.ribbon(geometry));
        }
        for (String name : MATERIALS) materials.put(name, ribbonShader(name));
    }

    private ShaderProgram ribbonShader(String name) {
        ShaderProgram shader = new ShaderProgram(Gdx.files.internal("skills/shaders/ribbon.vert"),
            Gdx.files.internal("skills/shaders/" + name + ".frag"));
        try {
            var material = new MeshMaterial(shader, MeshState.TRANSLUCENT, program -> {});
            for (Mesh mesh : meshes.values()) material.validate(mesh.getVertexAttributes());
            for (String input : new String[]{"a_texCoord0", "a_lane"}) {
                if (!shader.hasAttribute(input)) throw new IllegalArgumentException(name + " requires " + input);
            }
            MeshMaterial.require(shader, "u_time", GL20.GL_FLOAT);
            MeshMaterial.require(shader, "u_texture", GL20.GL_SAMPLER_2D);
            return shader;
        } catch (RuntimeException failure) {
            shader.dispose();
            throw failure;
        }
    }

    /** Compile the replacement first so an edit error leaves the live material usable. */
    public void reloadEffect(String name) {
        if (name.equals("ice_beam")) {
            ShaderProgram next = beamProgram();
            iceBeam.dispose();
            iceBeam = next;
            return;
        }
        if (programs.containsKey(name)) {
            programs.put(name, batchShader("skills/shaders/" + name + ".frag")).dispose();
            return;
        }
        if (!MATERIALS.contains(name)) throw new IllegalArgumentException("Unknown material " + name);
        materials.put(name, ribbonShader(name)).dispose();
    }

    private static ShaderProgram batchShader(String path) {
        ShaderProgram shader = new ShaderProgram(
            Gdx.files.internal("ui/shaders/sprite_batch.vert"),
            Gdx.files.internal(path));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(path + " shader failed to compile:\n" + log);
        }
        return shader;
    }

    public boolean has(String id) { return programs.containsKey(id); }

    /** Draws one shader quad of side {@code size} centered on (cx, cy). */
    public void draw(SpriteBatch batch, String id, float cx, float cy, float size,
                     float time, float dir, Color tint) {
        draw(batch, id, cx, cy, size, size, time, dir, tint);
    }

    /** Rectangular variant — for effects that must match a sprite's aspect. */
    public void draw(SpriteBatch batch, String id, float cx, float cy, float w, float h,
                     float time, float dir, Color tint) {
        ShaderProgram p = programs.get(id);
        batch.setShader(p);  // flushes pending default-shader quads, binds p
        p.setUniformf("u_time", time);
        if (p.hasUniform("u_dir")) p.setUniformf("u_dir", dir);
        p.setUniformf("u_tint", tint.r, tint.g, tint.b);
        // Optional envelope: shaders that fade with their phase declare u_alpha
        // and get the tint's alpha; the rest ignore it.
        if (p.hasUniform("u_alpha")) p.setUniformf("u_alpha", tint.a);
        // Premultiplied alpha: rgb carries both lit color and additive glow,
        // alpha carries occlusion, so one draw can darken and add light.
        batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.draw(pixel, cx - w * 0.5f, cy - h * 0.5f, w, h);
        batch.setShader(null);  // flushes our quad while these uniforms apply
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** For effects that set their own uniforms: bind, set, {@link #quad}, then {@link #end}. */
    public ShaderProgram begin(SpriteBatch batch, String id) {
        ShaderProgram p = programs.get(id);
        batch.setShader(p);
        batch.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        return p;
    }

    /** Four free corners (x, y, colour, u, v each), bottom-left first, clockwise. */
    public void quad(SpriteBatch batch, float[] vertices) { batch.draw(pixel, vertices, 0, 20); }

    public void end(SpriteBatch batch) {
        batch.setShader(null);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override
    public void dispose() {
        barrier.dispose();
        glass.dispose();
        parry.dispose();
        plane.dispose();
        models.dispose();
        iceBeam.dispose();
        for (var mesh : meshes.values()) mesh.dispose();
        for (var program : materials.values()) program.dispose();
        for (ShaderProgram p : programs.values()) p.dispose();
    }
}
