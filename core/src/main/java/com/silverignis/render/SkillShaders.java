package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Owns shared battle shader programs and the optional static ribbon mesh.
 * The pixel texture is borrowed from GeneratedAssets. */
public final class SkillShaders implements Disposable {

    public enum RibbonBackend { SPRITE_BATCH, MESH }

    private static final List<String> SHAPES = List.of("flame_claw", "wind_strike");
    private static final List<String> MATERIALS = List.of("flame_claw", "wind_strike");
    private static final String[] IDS = { "dark_blast", "wind_slash", "shield", "frost_trap", "guard", "parry", "freeze_shell" };

    private final Map<String, ShaderProgram> programs = new HashMap<>();
    private final Texture pixel;
    private final Mesh cylinder = MeshPrimitives.cylinder(48);
    private ShaderProgram iceBeam = beamProgram();

    public Mesh cylinder() { return cylinder; }
    public ShaderProgram iceBeam() { return iceBeam; }

    private static ShaderProgram beamProgram() {
        ShaderProgram shader = new ShaderProgram(Gdx.files.internal("shaders/mesh/textured.vert"),
            Gdx.files.internal("skills/shaders/ice_beam.frag"));
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException(log);
        }
        return shader;
    }
    /** Shared CPU geometry and its selected material, borrowed by a cast. */
    public record Ribbon(RibbonGeometry geometry, String material) {}

    private final Map<String, RibbonGeometry> shapes = new HashMap<>();
    private final Map<RibbonGeometry, RibbonMesh> meshes = new HashMap<>();
    private final Map<String, RibbonMaterial> materials = new HashMap<>();
    private final BillboardRibbon renderer = new BillboardRibbon();
    private final float[] ribbonBatch;

    /** Pair compatible position/UV/lane geometry with any registered ribbon material. */
    public Ribbon ribbon(String shape, String material) {
        RibbonGeometry geometry = shapes.get(shape);
        if (geometry == null || !MATERIALS.contains(material)) {
            throw new IllegalArgumentException("Unknown ribbon " + shape + " / " + material);
        }
        return new Ribbon(geometry, material);
    }

    public void drawRibbon(SpriteBatch batch, Ribbon ribbon, RibbonPlacement placement, float time) {
        if (ribbonBatch == null) {
            renderer.draw(batch, meshes.get(ribbon.geometry), materials.get(ribbon.material), placement, time);
            return;
        }
        float[] vertices = ribbon.geometry.vertices();
        for (int i = 0; i < vertices.length; i += 5) {
            ribbonBatch[i] = placement.placeX(vertices[i]);
            ribbonBatch[i + 1] = placement.placeY(vertices[i + 1]);
            ribbonBatch[i + 2] = Color.WHITE_FLOAT_BITS;
            ribbonBatch[i + 3] = vertices[i + 2];
            ribbonBatch[i + 4] = vertices[i + 3] + 2 * vertices[i + 4];
        }
        ShaderProgram shader = begin(batch, ribbon.material);
        shader.setUniformf("u_time", time);
        batch.draw(pixel, ribbonBatch, 0, vertices.length);
        end(batch);
    }

    private final ShaderProgram whiteOut, manaPulse;

    public SkillShaders(Texture pixel) {
        this(pixel, Boolean.getBoolean("evoforce.legacyClaw") ? RibbonBackend.SPRITE_BATCH : RibbonBackend.MESH);
    }

    public SkillShaders(Texture pixel, RibbonBackend backend) {
        this.pixel = pixel;
        whiteOut = batchShader("sprites/shaders/white_out.frag");
        manaPulse = batchShader("sprites/shaders/mana_pulse.frag");
        for (String id : IDS) {
            programs.put(id, batchShader("skills/shaders/" + id + ".frag"));
        }
        int maxFloats = 0;
        for (String name : SHAPES) {
            var geometry = RibbonGeometry.decode(Gdx.files.internal("skills/meshes/" + name + ".quads").readBytes());
            shapes.put(name, geometry);
            if (backend == RibbonBackend.MESH) meshes.put(geometry, new RibbonMesh(geometry));
            maxFloats = Math.max(maxFloats, geometry.vertices().length);
        }
        for (String name : MATERIALS) {
            String fragment = "skills/shaders/" + name + ".frag";
            if (backend == RibbonBackend.MESH) materials.put(name, new RibbonMaterial(fragment, pixel));
            else programs.put(name, batchShader(fragment));
        }
        ribbonBatch = backend == RibbonBackend.MESH ? null : new float[maxFloats];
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
        String fragment = "skills/shaders/" + name + ".frag";
        RibbonMaterial next = new RibbonMaterial(fragment, pixel);
        materials.put(name, next).dispose();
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

    public void drawManaPulse(SpriteBatch batch, TextureRegion frame, float x, float y, float size,
                              float strength) {
        batch.setShader(manaPulse);
        manaPulse.setUniformf("u_strength", strength);
        manaPulse.setUniformf("u_texel", 1f / frame.getTexture().getWidth(), 1f / frame.getTexture().getHeight());
        manaPulse.setUniformf("u_frame", frame.getU(), frame.getV(), frame.getU2(), frame.getV2());
        batch.draw(frame, x, y, size, size);
        batch.setShader(null);
    }

    /** Draws a sprite blended toward white by {@code amount} (0..1): the hurt flash. */
    public void drawWhiteOut(SpriteBatch batch, TextureRegion region, float x, float y, float w, float h,
                             float amount) {
        batch.setShader(whiteOut);
        whiteOut.setUniformf("u_amount", amount);
        batch.draw(region, x, y, w, h);
        batch.setShader(null);
    }

    @Override
    public void dispose() {
        cylinder.dispose();
        iceBeam.dispose();
        for (var mesh : meshes.values()) mesh.dispose();
        for (var material : materials.values()) material.dispose();
        whiteOut.dispose();
        manaPulse.dispose();
        for (ShaderProgram p : programs.values()) p.dispose();
    }
}
