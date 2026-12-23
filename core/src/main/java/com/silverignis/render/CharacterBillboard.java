package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.components.Team;
import com.silverignis.entities.Battlefield;
import com.silverignis.render.WorldRenderer.WorldMesh;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.status.visuals.StatusFx;

/** One camera-facing quad per actor. The shadow and frost shell retain their own draw layers. */
public final class CharacterBillboard implements SceneRenderable {
    public interface Actor extends Combatant {
        StatusFx statusFx();
        float visualHeight();
        default float manaGlow() { return 0f; }
    }

    /** Session-owned geometry and program. The shadow and animation textures are borrowed. */
    public static final class Resources implements Disposable {
        private final Texture shadow;
        private final ShaderProgram shader;
        private final Mesh quad;

        public Resources(Texture shadow) {
            this.shadow = shadow;
            shader = new ShaderProgram(Gdx.files.internal("shaders/mesh/textured.vert"),
                Gdx.files.internal("sprites/shaders/character.frag"));
            if (!shader.isCompiled()) {
                String log = shader.getLog();
                shader.dispose();
                throw new IllegalStateException(log);
            }
            quad = new Mesh(true, 4, 6, VertexAttribute.Position(), VertexAttribute.TexCoords(0))
                .setVertices(new float[]{
                    -.5f, 0, 0, 0, 1,   .5f, 0, 0, 1, 1,
                     .5f, 1, 0, 1, 0,  -.5f, 1, 0, 0, 0
                }).setIndices(new short[]{0, 1, 2, 2, 3, 0});
        }

        @Override public void dispose() {
            quad.dispose();
            shader.dispose();
        }
    }

    private final Actor actor;
    private final Texture shadow;
    private final Matrix4 world = new Matrix4();
    private final WorldMesh solid, blended;
    private final Color tint = new Color();
    private final Vector2 foot = new Vector2();
    private TextureRegion frame;
    private float unit, size, x, y, flash, glow, shadowAlpha;

    public CharacterBillboard(Resources resources, Actor actor) {
        this.actor = actor;
        shadow = resources.shadow;
        solid = new WorldMesh(resources.quad, new MeshMaterial(resources.shader, MeshState.SOLID,
            program -> bind(program, true)), world);
        blended = new WorldMesh(resources.quad, new MeshMaterial(resources.shader, MeshState.TRANSLUCENT,
            program -> bind(program, false)), world);
    }

    public void submit(WorldRenderer renderer, RenderContext rc) {
        if (actor.isDead()) return;
        var animation = actor.getAnimController();
        float col = actor.getVisualCol(rc.lag());
        float row = actor.getVisualRow(rc.lag());
        rc.tileWorld(col, row, foot);
        float alpha = animation.getRenderAlpha();
        shadowAlpha = actor.getTeam() == Team.PLAYER ? 1f : .5f * alpha;
        renderer.submit(ground);

        frame = animation.currentFrame();
        if (frame == null || alpha <= 0f) return;
        actor.statusFx().spriteColor(tint, alpha);
        flash = animation.hurtFlash();
        glow = flash > 0f ? 0f : actor.manaGlow();
        unit = rc.panelWidth() * rc.tileDepthScale(row);
        size = unit * animation.frameScale();
        float shake = actor.getActionController().hitShake() * unit * .05f;
        float lift = actor.visualHeight() - (size - unit) * .5f;
        x = foot.x - size * .5f + shake;
        y = foot.y + lift;
        rc.billboard(world, Battlefield.floorX(col), Battlefield.floorZ(row), foot.x, shake, lift, size);
        if (tint.a >= .999f) renderer.submit(solid);
        renderer.submit(blended);
        renderer.submit(this);
    }

    private void bind(ShaderProgram shader, boolean opaque) {
        Texture texture = frame.getTexture();
        texture.bind(0);
        shader.setUniformi("u_texture", 0);
        shader.setUniformf("u_frame", frame.getU(), frame.getV(), frame.getU2(), frame.getV2());
        shader.setUniformf("u_texel", 1f / texture.getWidth(), 1f / texture.getHeight());
        shader.setUniformf("u_tint", tint);
        shader.setUniformf("u_flash", flash);
        shader.setUniformf("u_strength", glow);
        shader.setUniformf("u_solid", opaque ? 1f : 0f);
    }

    private final SceneRenderable ground = new SceneRenderable() {
        @Override public float depth() { return CharacterBillboard.this.depth(); }
        @Override public RenderLayer layer() { return RenderLayer.GROUND; }
        @Override public void render(RenderContext rc) {
            float width = rc.panelWidth() * .75f;
            rc.batch.setColor(1, 1, 1, shadowAlpha);
            rc.batch.draw(shadow, foot.x - width * .5f, foot.y, width, rc.panelRenderHeight() * .35f);
            rc.batch.setColor(Color.WHITE);
        }
    };

    @Override public float depth() { return Battlefield.floorZ(actor.getVisualRow()); }
    @Override public RenderLayer layer() { return RenderLayer.BILLBOARD; }
    @Override public void render(RenderContext rc) {
        actor.statusFx().drawFrost(rc, frame, x, y, size, unit);
    }
}
