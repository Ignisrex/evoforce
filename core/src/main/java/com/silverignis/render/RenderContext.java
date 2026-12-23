package com.silverignis.render;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.Matrix4;
import com.silverignis.entities.Battlefield;
import com.silverignis.environment.GameEnvironment;
import com.silverignis.systems.FixedStepClock;

/**
 * What a {@link SceneRenderable} is allowed to reach during a draw: the batch,
 * the font, and the tile → screen mapping. Deliberately offers no route back
 * into the simulation.
 *
 * This is where the old BattleContext projection cache went. It is not cached
 * any more — a projection is a matrix multiply and there are a few dozen a
 * frame, so baking them bought nothing and cost the resize() coupling that kept
 * combat from being constructible without a viewport.
 */
public final class RenderContext {

    public final SpriteBatch batch;
    public final BitmapFont font;

    /** Procedural skill visuals; {@code null} in screen-space contexts. */
    public final SkillShaders skillShaders;
    public final WorldSprites sprites;

    private final GameEnvironment env;

    private final Vector2 scratch = new Vector2();

    /** 0..1 past the last sim tick; set by GameScreen each render. */
    public float alpha = 1f;

    /** Draw filters for grouped effects. Hidden components still advance normally. */
    public boolean drawRoots = true;
    public boolean drawAttachments = true;

    /** Seconds the draw sits behind the last sim tick. */
    public float lag() { return (1f - alpha) * FixedStepClock.DT; }

    public RenderContext(SpriteBatch batch, BitmapFont font, GameEnvironment gameEnvironment,
                         SkillShaders skillShaders, WorldSprites sprites) {
        this.sprites = sprites;
        this.batch = batch;
        this.font = font;
        this.env = gameEnvironment;
        this.skillShaders = skillShaders;
    }

    /** Identity projection for flat UI stages: (x, z) pass through as screen coords. */
    public static RenderContext screenSpace(SpriteBatch batch) {
        return new RenderContext(batch, null, null, null, null);
    }

    public Vector2 project(float worldX, float worldZ) { return env.project(worldX, worldZ); }
    public Vector2 project(float worldX, float worldZ, Vector2 out) {
        return env == null ? out.set(worldX, worldZ) : env.project(worldX, worldZ, out);
    }

    /** Project actual elevation. Do not apply billboard height or depthScale again. */
    public Vector2 project(float worldX, float worldY, float worldZ, Vector2 out) {
        if (env == null) throw new IllegalStateException("World projection requires a scene camera");
        return env.project(worldX, worldY, worldZ, out);
    }

    /** Preserve the authored reach and height while keeping the lowest vertex above the panels. */
    public RibbonPlacement placeRibbon(Matrix4 plane, float startX, float endX, float z, float minY) {
        float footX = project(startX, z, scratch).x;
        billboard(plane, startX, z, footX, 0, 0, depthScale(z));
        float span = (endX - startX) / plane.getScaleX();
        float bottom = minY * plane.val[Matrix4.M11];
        if (bottom < .04f) {
            // Moving every vertex the same fraction along its view ray preserves projection.
            var eye = env.camera().position;
            float fraction = (.04f - bottom) / (eye.y - bottom);
            float keep = 1f - fraction;
            plane.setTranslation(startX * keep + eye.x * fraction, eye.y * fraction,
                z * keep + eye.z * fraction).scale(keep, keep, 1);
        }
        return new RibbonPlacement(0, 0, span, 1);
    }

    /** Orient a world-space effect at its actual elevation without projecting it onto the floor. */
    public void faceCamera(Matrix4 world, Vector3 center) {
        var camera = env.camera();
        world.setToLookAt(camera.direction, camera.up).tra().setTranslation(center);
    }

    /** Convert viewport offsets into a camera-facing plane through the floor anchor. */
    void billboard(Matrix4 world, float x, float z, float footX, float dx, float dy, float size) {
        var camera = env.camera();
        float scale = 1f / (project(x + 1f, z, scratch).x - footX);
        world.setToLookAt(camera.direction, camera.up).tra();
        world.setTranslation(x, 0, z).translate(dx * scale, dy * scale, 0).scale(size * scale, size * scale, 1);
    }

    public float depthScale(float worldZ){ return env == null ? 1f : env.depthScale(worldZ); }

    // ── tile space ────────────────────────────────────────────────────────
    // Columns and rows are continuous so a projectile or a mid-step entity can
    // sit between tiles. The returned Vector2 is reused — read it before the
    // next call.

    /** Shared scratch — read it before the next call. Use the {@code out}
     *  overload when you need two tile positions live at once. */
    public Vector2 tileWorld(float col, float row) {
        return tileWorld(col, row, scratch);
    }

    public Vector2 tileWorld(float col, float row, Vector2 out) {
        return project(Battlefield.floorX(col), Battlefield.floorZ(row), out);
    }

    public float tileDepthScale(float row) { return depthScale(Battlefield.floorZ(row)); }

    /** Panel draw sizes, forwarded so a renderable needs only this one object. */
    public float panelWidth()        { return Battlefield.getPanelWidth(); }
    public float panelHeight()       { return Battlefield.getPanelHeight(); }
    public float panelRenderHeight() { return Battlefield.getPanelRenderHeight(); }
}
