package com.silverignis.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.silverignis.animation.AnimSet;
import com.silverignis.animation.FrameClip;
import com.silverignis.components.Caster;
import com.silverignis.components.Team;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.render.*;
import com.silverignis.render.WorldRenderer.WorldMesh;
import com.silverignis.screens.state.PlayState;

/** Sample the actual battle color target after resolve and before bloom. */
final class WorldPassCheck implements SceneRenderable {
    private final VfxPreview app;
    private final PlayState play;
    private final Mesh quad = new Mesh(true, 4, 6, VertexAttribute.Position(), VertexAttribute.TexCoords(0));
    private final ShaderProgram shader = new ShaderProgram(Gdx.files.internal("shaders/mesh/textured.vert"),
        Gdx.files.internal("shaders/mesh/textured.frag"));
    private final Vector3 tile = CombatSpace.tileCenter(2, 1, new Vector3());
    private int pixel;
    private CharacterBillboard actor;
    private final Vector3 probe = new Vector3(tile);

    private WorldPassCheck(VfxPreview app, PlayState play) {
        this.app = app;
        this.play = play;
        quad.setVertices(new float[]{-1,-1,0,0,0, 1,-1,0,1,0, 1,1,0,1,1, -1,1,0,0,1});
        quad.setIndices(new short[]{0,1,2, 2,3,0});
    }

    static void run(VfxPreview app, PlayState play) {
        var check = new WorldPassCheck(app, play);
        var original = app.rendering.msaa();
        try {
            for (var mode : app.rendering.supportedModes()) {
                app.rendering.setMsaa(mode);
                app.resize(960, 600);
                app.bloomEffect.setBloomIntensity(0);
                check.verify();
                app.resize(VfxPreview.WIDTH, VfxPreview.HEIGHT);
                app.bloomEffect.setBloomIntensity(.72f);
                check.verify();
                check.verifyActor();
                if (app.rendering.msaa() != mode) throw new AssertionError("MSAA fallback");
                System.out.println("World passes verified " + mode);
            }
        } finally {
            app.rendering.setMsaa(original);
            check.shader.dispose();
            check.quad.dispose();
        }
    }

    private WorldMesh plane(float distance, Color tint, MeshState state) {
        var center = tile.cpy().lerp(app.environment.camera().position, distance);
        var material = MeshMaterial.textured(shader, state, app.generated.pixel(), tint,
            state == MeshState.SOLID ? .75f : 0f);
        return new WorldMesh(quad, material, new Matrix4().setToTranslation(center));
    }

    private void verify() {
        int arena = sample();
        if (sample(plane(-.03f, Color.RED, MeshState.SOLID)) != arena) throw new AssertionError("Arena depth");
        var green = plane(.03f, Color.GREEN, MeshState.SOLID);
        var hole = plane(.12f, new Color(1, 1, 1, .5f), MeshState.SOLID);
        var red = plane(.09f, new Color(1, 0, 0, .5f), MeshState.TRANSLUCENT);
        var blue = plane(.06f, new Color(0, 0, 1, .5f), MeshState.TRANSLUCENT);
        if (sample(hole, green) != 0x00ff00ff) throw new AssertionError("Cutout depth");
        Color color = new Color(sample(red, blue, hole, green));
        if (Math.abs(color.r - .5f) > .02f || Math.abs(color.g - .25f) > .02f ||
            Math.abs(color.b - .25f) > .02f || sample(blue, red, green) != Color.rgba8888(color)) {
            throw new AssertionError("Transparent order " + color);
        }
        if (sample() != arena) throw new AssertionError("Stale mesh");
    }

    private void verifyActor() {
        // A two-texel frame has a solid blue left half and an empty right half.
        Pixmap image = new Pixmap(2, 1, Pixmap.Format.RGBA8888);
        image.drawPixel(0, 0, 0x0000ffff);
        Texture texture = new Texture(image);
        image.dispose();
        try {
            var clip = new FrameClip(Array.with(new TextureRegion(texture)), 1f, true);
            var player = new Player(2, 1, Monster.BEASTKIN, new AnimSet(clip), new Caster(Team.PLAYER),
                app.session.playerProfile.getStats());
            actor = new CharacterBillboard(app.characters, player);
            var camera = app.environment.camera();
            probe.set(tile).mulAdd(camera.up, .55f).add(-.24f, 0, 0);
            var behind = plane(0, Color.GREEN, MeshState.SOLID);
            behind.world().setToLookAt(camera.direction, camera.up).tra()
                .setTranslation(tile).translate(0, .55f, -.1f);
            if (sample(behind) != 0x0000ffff) throw new AssertionError("Character coverage");
            probe.x += .48f;
            if (sample(behind) != 0x00ff00ff) throw new AssertionError("Transparent hole");
            probe.x -= .48f;
            behind.world().translate(0, 0, .2f);
            if (sample(behind) != 0x00ff00ff) throw new AssertionError("Foreground occlusion");
            behind.world().translate(0, 0, -.2f);
            player.getAnimController().enterHurt();
            if (new Color(sample(behind)).r < .25f) throw new AssertionError("Hurt flash");
            player.getAnimController().enterDeath();
            player.getAnimController().update(.5f, false);
            Color faded = new Color(sample(behind));
            if (Math.abs(faded.g - .5f) > .02f || Math.abs(faded.b - .5f) > .02f) {
                throw new AssertionError("Character fade " + faded);
            }
        } finally {
            actor = null;
            probe.set(tile);
            texture.dispose();
        }
    }

    private int sample(WorldMesh... meshes) {
        app.rendering.beginFrame();
        play.renderScene(app.batch, () -> {
            if (actor != null) actor.submit(app.worldRenderer, app.renderContext);
            for (var mesh : meshes) app.worldRenderer.submit(mesh);
            app.worldRenderer.submit(this);
        });
        app.rendering.endFrame();
        if (Gdx.gl.glGetError() != GL20.GL_NO_ERROR) throw new AssertionError("World GL error");
        return pixel;
    }

    @Override public float depth() { return 0; }
    @Override public RenderLayer layer() { return RenderLayer.OVERLAY; }

    @Override public void render(RenderContext rc) {
        if (Gdx.gl.glIsEnabled(GL20.GL_DEPTH_TEST)) throw new AssertionError("Overlay depth");
        rc.batch.flush();
        Vector3 p = app.environment.camera().project(probe.cpy(), 0, 0,
            app.viewport.getScreenWidth(), app.viewport.getScreenHeight());
        Pixmap image = Pixmap.createFromFrameBuffer((int)p.x, (int)p.y, 1, 1);
        pixel = image.getPixel(0, 0);
        image.dispose();
    }
}
