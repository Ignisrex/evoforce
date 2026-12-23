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
import com.silverignis.entities.Battlefield;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import com.silverignis.particles.Channel;
import com.silverignis.particles.EffectDef;
import com.silverignis.particles.ParticleEngine;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.render.*;
import com.silverignis.render.WorldRenderer.WorldMesh;
import com.silverignis.screens.state.PlayState;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.VisualState;
import com.silverignis.skills.visuals.beam.IceBeamVisual;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Sample the actual battle color target after resolve and before bloom. */
final class WorldPassCheck implements SceneRenderable {
    private final VfxPreview app;
    private final PlayState play;
    private final Mesh quad = new Mesh(true, 4, 6, VertexAttribute.Position(), VertexAttribute.TexCoords(0));
    private final ShaderProgram shader = new ShaderProgram(Gdx.files.internal("shaders/mesh/textured.vert"),
        Gdx.files.internal("shaders/mesh/textured.frag"));
    private final Vector3 tile = CombatSpace.tileCenter(2, 1, new Vector3());
    private int pixel;
    private final List<WorldMesh> props = new ArrayList<>();
    private final IceBeamVisual beam = new IceBeamVisual();
    private final VisualState cast = new VisualState();
    private CharacterBillboard actor;
    private final ParticleEngine effects = new ParticleEngine();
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
                check.verifyParticles();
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
            Vector3 moving = probe.cpy().mulAdd(camera.direction, .12f);
            particle(1, Color.RED, moving);
            effects.update(.001f);
            if (sample() != 0x0000ffff) throw new AssertionError("Particle leaked through actor");
            moving.mulAdd(camera.direction, -.24f);
            if (new Color(sample()).r < .98f) throw new AssertionError("Particle failed to cross actor");
            String before = Mesh.getManagedStatus();
            var models = new GlbAssets();
            CharacterBillboard view = actor;
            try {
                verifyPrism(models);
            } finally {
                actor = view;
                props.clear();
                models.dispose();
            }
            if (!before.equals(Mesh.getManagedStatus())) throw new AssertionError("GLB mesh leak");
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

    /** Reuse the actual cave GLB with an unlit material so occlusion has an exact pixel value. */
    private void verifyPrism(GlbAssets models) {
        var material = MeshMaterial.textured(shader, MeshState.SOLID, app.generated.pixel(), Color.GREEN);
        var fan = models.place("models/props/cave/prism_fan.glb", new Matrix4());
        GlbAssets.collectStatic(fan, material, props);
        if (props.size() != 4) throw new AssertionError("Expected four fan nodes");
        for (int i = 1; i < props.size(); i++) {
            if (props.get(i).mesh() != props.getFirst().mesh()) throw new AssertionError("Duplicate fan mesh");
            for (int k = 0; k < i; k++) {
                if (Arrays.equals(props.get(i).world().val, props.get(k).world().val)) {
                    throw new AssertionError("Duplicate fan transform");
                }
            }
        }
        props.clear();
        var camera = app.environment.camera();
        var center = probe.cpy().lerp(camera.position, .12f);
        var placement = new Matrix4().setToTranslation(center).translate(0, -.65f, 0);
        String path = "models/props/cave/prism.glb";
        var prop = models.place(path, placement);
        if (prop.model != models.place(path, new Matrix4()).model) throw new AssertionError("GLB cache");
        GlbAssets.collectStatic(prop, material, props);
        if (props.size() != 1 || props.getFirst().count() != 132) throw new AssertionError("Prism triangles");
        if (sample() != 0x00ff00ff) throw new AssertionError("Prism must occlude character and particle");
        effects.clear(Channel.COMBAT);
        actor = null;
        cast.phase = Phase.ACTIVE;
        cast.phaseProgress = .5f;
        cast.activeFrames = 42;
        cast.row = 1;
        cast.nearCol = 1;
        cast.farCol = Battlefield.COLS - 1;
        cast.dir = 1;
        if (sample() != 0x00ff00ff) throw new AssertionError("Prism must occlude Ice Beam");
        props.clear();
        int visible = sample();
        cast.phase = Phase.RECOVERY;
        if (visible == sample()) throw new AssertionError("Beam missed the prism probe");
    }

    private void particle(int count, Color color, Vector3 position) {
        EffectDef.effect().emitter(e -> e.burst(count).size(.15f).speed(0).life(1).alphaBlend()
            .texture(app.generated.pixel()).color(color).followAnchor())
            .build().play(effects, out -> out.set(position), Channel.COMBAT);
    }

    private void verifyParticles() {
        // Two particles submitted near-first straddle a translucent green plane.
        var eye = app.environment.camera().position;
        particle(1, new Color(1, 0, 0, .5f), tile.cpy().lerp(eye, .09f));
        particle(1, Color.BLUE, tile.cpy().lerp(eye, .03f));
        effects.update(.001f);
        var glass = plane(.06f, new Color(0, 1, 0, .5f), MeshState.TRANSLUCENT);
        Color mixed = new Color(sample(glass));
        if (Math.abs(mixed.r - .5f) > .02f || Math.abs(mixed.g - .25f) > .02f ||
            Math.abs(mixed.b - .25f) > .02f || app.particleBatch.drawCalls() != 2) {
            throw new AssertionError("Particle/mesh order " + mixed);
        }
        effects.clear(Channel.COMBAT);
        // Animated atlas frame switches from red to green, then blends additively over blue.
        Pixmap atlas = new Pixmap(2, 1, Pixmap.Format.RGBA8888);
        atlas.drawPixel(0, 0, 0xff0000ff);
        atlas.drawPixel(1, 0, 0x00ff00ff);
        Texture texture = new Texture(atlas);
        atlas.dispose();
        try {
            TextureRegion[][] clip = {{new TextureRegion(texture, 0, 0, 1, 1), new TextureRegion(texture, 1, 0, 1, 1)}};
            var position = tile.cpy().lerp(eye, .09f);
            EffectDef.effect().emitter(e -> e.animations(clip).burst(1).size(.2f).speed(0).life(1))
                .build().play(effects, out -> out.set(position), Channel.COMBAT);
            var blue = plane(.03f, Color.BLUE, MeshState.SOLID);
            effects.update(.25f);
            Color early = new Color(sample(blue));
            effects.update(.5f);
            Color late = new Color(sample(blue));
            if (early.r < .72f || early.g > .01f || late.g < .23f || late.r > .01f || late.b < .99f) {
                throw new AssertionError("Animated additive particle " + early + " / " + late);
            }
        } finally {
            effects.clear(Channel.COMBAT);
            texture.dispose();
        }

        // Same texture and blend across emitters. Only the 1024-quad page limit should split draws.
        particle(1024, Color.BLUE, tile.cpy().lerp(eye, .03f));
        particle(1025, Color.RED, tile.cpy().lerp(eye, .09f));
        effects.update(.001f);
        if (new Color(sample()).r < .98f || app.particleBatch.size() != 2049 || app.particleBatch.drawCalls() != 3) {
            throw new AssertionError("Particle page boundary");
        }
        effects.clear(Channel.COMBAT);
        sample();
        if (app.particleBatch.drawCalls() != 0) throw new AssertionError("Stale particle draw");
    }

    private int sample(WorldMesh... meshes) {
        app.rendering.beginFrame();
        play.renderScene(app.batch, effects, () -> {
            app.worldRenderer.drawEnvironment(app.environment.camera(), props);
            if (cast.phase == Phase.ACTIVE) beam.submit(app.worldRenderer, app.renderContext, cast, null);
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
