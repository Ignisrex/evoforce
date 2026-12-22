package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.Map;

/**
 * Procedural in-flight skill visuals (skills/shaders/*.frag), each drawn as a
 * single quad over the shared 1x1 white pixel so the fragment shader gets
 * clean 0..1 UVs. A skill opts in via its {@code "shader"} field in
 * skills.json; the id must be listed here so a typo fails at boot, not
 * mid-battle.
 *
 * Each draw swaps the batch shader and blend func and restores both — the
 * same discipline as ParticleEngine.draw — so it can sit anywhere in the
 * sorted billboard bucket. Costs two extra flushes per projectile.
 */
public final class SkillShaders implements Disposable {

    private static final String[] IDS = { "flame_claw", "dark_blast", "wind_slash", "shield", "frost_trap", "guard", "parry", "freeze_shell" };

    private final Map<String, ShaderProgram> programs = new HashMap<>();
    private final Texture pixel;
    // Blender quads in local space: x, y, u, v. Batch vertices also need packed color.
    private final float[] claw = loadClaw();
    private final float[] clawBatch = new float[claw.length / 4 * 5];

    /** Local ribbon samples for optional attachments, derived once from the exported quad UVs. */
    public record ClawPoint(float x, float y, float u, int lane, float dx, float dy, float du) {}

    private final java.util.List<ClawPoint> clawPath = sampleClaw();

    public java.util.List<ClawPoint> clawPath() { return clawPath; }

    private java.util.List<ClawPoint> sampleClaw() {
        var path = new java.util.ArrayList<ClawPoint>();
        // Export order within a quad is start-left, end-left, end-right, start-right.
        for (int i = 0; i < claw.length; i += 16) {
            float x0 = (claw[i] + claw[i + 12]) * .5f;
            float y0 = (claw[i + 1] + claw[i + 13]) * .5f;
            float x1 = (claw[i + 4] + claw[i + 8]) * .5f;
            float y1 = (claw[i + 5] + claw[i + 9]) * .5f;
            path.add(new ClawPoint(x0, y0, claw[i + 2], (int) (claw[i + 3] / 2),
                x1 - x0, y1 - y0, claw[i + 6] - claw[i + 2]));
        }
        return java.util.List.copyOf(path);
    }

    private static float[] loadClaw() {
        byte[] bytes = Gdx.files.internal("skills/meshes/flame_claw.quads").readBytes();
        if (bytes.length == 0 || bytes.length % 64 != 0) throw new IllegalStateException("Invalid claw quads");
        float[] vertices = new float[bytes.length / Float.BYTES];
        java.nio.ByteBuffer.wrap(bytes).asFloatBuffer().get(vertices);
        return vertices;
    }

    public void drawClaw(SpriteBatch batch, float x, float y, float span, float scale, float time) {
        for (int i = 0, j = 0; i < claw.length; i += 4) {
            clawBatch[j++] = x + span * claw[i];
            clawBatch[j++] = y + scale * claw[i + 1];
            clawBatch[j++] = Color.WHITE_FLOAT_BITS;
            clawBatch[j++] = claw[i + 2];
            clawBatch[j++] = claw[i + 3];
        }
        ShaderProgram shader = begin(batch, "flame_claw");
        shader.setUniformf("u_time", time);
        batch.draw(pixel, clawBatch, 0, clawBatch.length);
        end(batch);
    }

    private final ShaderProgram whiteOut, manaPulse;

    public SkillShaders(Texture pixel) {
        this.pixel = pixel;
        whiteOut = spriteShader("white_out");
        manaPulse = spriteShader("mana_pulse");
        for (String id : IDS) {
            ShaderProgram p = new ShaderProgram(
                    Gdx.files.internal("ui/shaders/sprite_batch.vert"),
                    Gdx.files.internal("skills/shaders/" + id + ".frag"));
            if (!p.isCompiled()) {
                throw new IllegalStateException("skill shader '" + id + "' failed to compile:\n" + p.getLog());
            }
            programs.put(id, p);
        }
    }

    private static ShaderProgram spriteShader(String name) {
        ShaderProgram shader = new ShaderProgram(
            Gdx.files.internal("ui/shaders/sprite_batch.vert"),
            Gdx.files.internal("sprites/shaders/" + name + ".frag"));
        if (!shader.isCompiled())
            throw new IllegalStateException(name + " shader failed to compile:\n" + shader.getLog());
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
        whiteOut.dispose();
        manaPulse.dispose();
        for (ShaderProgram p : programs.values()) p.dispose();
    }
}
