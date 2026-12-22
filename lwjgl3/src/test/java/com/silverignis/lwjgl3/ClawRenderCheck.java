package com.silverignis.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.profiling.GLProfiler;
import com.badlogic.gdx.math.MathUtils;
import com.silverignis.Main;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.Channel;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.SceneRenderable;
import com.silverignis.render.RibbonPlacement;
import com.silverignis.skills.SkillInstance;
import com.silverignis.skills.SkillContext;
import com.silverignis.render.SkillShaders;
import com.silverignis.screens.GameScreen;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.visuals.VisualScene;
import com.silverignis.render.WorldRenderer;
import com.silverignis.skills.visuals.VisualEvent;
import com.silverignis.systems.combat.ContactResult;
import com.silverignis.skills.visuals.VisualState;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

/** Script only visual events. Render each frozen snapshot twice through PlayState, including bloom. */
public final class ClawRenderCheck extends Main {
    private static final float DT = 1f / 60;
    private static final int SAMPLES = 100;
    private GameScreen battle;
    private RenderContext selected;
    private RenderContext reference;
    private boolean ran;
    private SceneRenderable probe;

    private ClawRenderCheck() {
        super(new DesktopRenderTools());
    }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(1280, 720);
        config.setPreferencesConfig(System.getProperty("claw.output") + "/prefs/", Files.FileType.Absolute);
        config.useVsync(false);
        new Lwjgl3Application(new ClawRenderCheck(), config);
    }

    private final class Cast extends SkillInstance {
        private final VisualScene scene = new VisualScene();
        private final WorldRenderer tails = new WorldRenderer();
        private final VisualState state = visualState;
        private final boolean hit;

        Cast(String skill, int dir, int row, int first, int count, boolean hit) {
            super(battle.encounter.player().getCaster().getDeck().all().stream()
                .filter(card -> card.getId().equals(skill)).findFirst().orElseThrow(), battle.encounter.player());
            battle.encounter.combat().spawn(this);
            this.hit = hit;
            state.dir = dir;
            state.row = row;
            state.element = getDef().getElement();
            for (int i = 0; i < count; i++) state.hitTiles.add(first + i * dir);
            visual.onEvent(new VisualEvent.Enter(Phase.WINDUP), state, particles);
        }

        @Override public void update(float delta, SkillContext ctx) {
            throw new AssertionError("Scripted casts advance only via step");
        }

        void step(int tick) {
            scene.tick(DT);
            if (visual.isDone()) return;
            state.phase = tick < 0 ? Phase.WINDUP : Phase.ACTIVE;
            state.phaseProgress = Math.min(1f, (tick + 8) / 8f);
            state.casterInHitstop = hit && tick >= 0 && tick < 15;
            if (tick == 0) {
                visual.onEvent(new VisualEvent.Enter(Phase.ACTIVE), state, particles);
                if (hit) {
                    for (int i = 0; i < state.hitTiles.size; i++) {
                        var point = new VisualEvent.Point(Battlefield.floorX(state.hitTiles.get(i)), 0, depth());
                        var result = new ContactResult(ContactResult.Outcome.HIT, 15, 15);
                        visual.onEvent(new VisualEvent.Contact(point, result, null), state, particles);
                    }
                }
            }
            if (tick == (hit ? 33 : 18)) visual.onEvent(VisualEvent.Lifecycle.END, state, particles);
            state.elapsed += DT;
            visual.tick(DT, state);
            visual.transferTo(scene);
        }

        public float depth() { return Battlefield.floorZ(state.row); }
        public RenderLayer layer() { return RenderLayer.BILLBOARD; }
        public void render(RenderContext rc) {
            var shader = batch.getShader();
            int color = Float.floatToRawIntBits(batch.getPackedColor());
            int src = batch.getBlendSrcFunc(), dst = batch.getBlendDstFunc();
            visual.render(selected, state);
            scene.submit(tails);
            tails.flush(selected);
            if (!batch.isDrawing() || batch.getShader() != shader || batch.getBlendSrcFunc() != src
                || batch.getBlendDstFunc() != dst || Float.floatToRawIntBits(batch.getPackedColor()) != color) {
                throw new AssertionError("Strike changed the following sprite's batch state");
            }
        }
    }

    private void draw(RenderContext context) {
        selected = context;
        rendering.beginFrame();
        if (probe != null) worldRenderer.submit(probe);
        battle.playState.render(batch);
        rendering.endFrame();
        if (Gdx.gl.glGetError() != GL20.GL_NO_ERROR) throw new AssertionError("GL error");
    }

    private Pixmap capture(RenderContext context, String name) {
        draw(context);
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, viewport.getScreenWidth(), viewport.getScreenHeight());
        PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("claw.output")).child(name + ".png"), image, 3, true);
        return image;
    }

    private void compare(RenderContext candidate, String name) {
        Pixmap a = capture(reference, name + "-batch");
        Pixmap b = capture(candidate, name + "-mesh");
        int changed = 0, peak = 0;
        var left = a.getPixels();
        var right = b.getPixels();
        for (int i = 0; i < left.limit(); i++) {
            int diff = Math.abs((left.get(i) & 255) - (right.get(i) & 255));
            if (diff > 2) changed++;
            peak = Math.max(peak, diff);
        }
        int channels = left.limit();
        a.dispose();
        b.dispose();
        System.out.printf("%s: peak=%d, channels above 2=%d%n", name, peak, changed);
        if (peak > 16 || changed > channels / 10000) throw new AssertionError("Render mismatch: " + name);
    }

    private void profile(RenderContext candidate, Cast[] casts) {
        var profiler = new GLProfiler(Gdx.graphics);
        profiler.enable();
        var memory = ManagementFactory.getPlatformMXBean(com.sun.management.ThreadMXBean.class);
        long[][] times = new long[2][SAMPLES];
        long[] bytes = new long[2];
        int[] calls = new int[2], flushes = new int[2], switches = new int[2];
        // Alternate order to limit warmup and scheduling bias. glFinish includes GPU completion.
        for (int i = -30; i < SAMPLES; i++) {
            for (int j = 0; j < 2; j++) {
                int k = (i + j) & 1;
                profiler.reset();
                int before = batch.totalRenderCalls;
                long alloc = memory.getCurrentThreadAllocatedBytes();
                long start = System.nanoTime();
                draw(k == 0 ? reference : candidate);
                Gdx.gl.glFinish();
                if (i < 0) continue;
                times[k][i] = System.nanoTime() - start;
                bytes[k] += memory.getCurrentThreadAllocatedBytes() - alloc;
                calls[k] += profiler.getDrawCalls();
                switches[k] += profiler.getShaderSwitches();
                flushes[k] += batch.totalRenderCalls - before;
            }
        }
        profiler.disable();
        System.out.printf("Two-way batch/mesh handoffs per frame: %d%n", casts.length);
        for (int k = 0; k < 2; k++) {
            Arrays.sort(times[k]);
            System.out.printf("%s p50=%.3fms p95=%.3fms draws=%d spriteFlushes=%d shaderBinds=%d bytes/frame=%d%n",
                k == 0 ? "batch" : "mesh", times[k][49]/1e6, times[k][94]/1e6, calls[k]/SAMPLES,
                flushes[k]/SAMPLES, switches[k]/SAMPLES, bytes[k]/SAMPLES);
        }
    }

    @Override public void render() {
        if (ran) return;
        ran = true;
        if (Boolean.getBoolean("evoforce.legacyClaw")) throw new IllegalStateException("Mesh path disabled");
        var shaders = new SkillShaders(generated.pixel(), SkillShaders.RibbonBackend.SPRITE_BATCH);
        reference = new RenderContext(batch, font, environment, shaders);
        var candidate = renderContext;
        for (int pass = 0; pass < 3; pass++) {
            MathUtils.random.setSeed(42);
            battle = new GameScreen(this);
            resize(pass == 1 ? 960 : 1280, pass == 1 ? 540 : 720);
            particles.clear(Channel.COMBAT);
            particles.seed(42);
            MathUtils.random.setSeed(42);
            var deck = battle.encounter.player().getCaster().getDeck();
            for (String id : new String[]{"wind_strike", "flame_claw"}) {
                if (deck.all().stream().noneMatch(skill -> id.equals(skill.getId()))) {
                    throw new AssertionError("Missing starter " + id);
                }
            }
            Cast[] casts = switch (pass) {
                case 0 -> new Cast[]{new Cast("flame_claw", -1, 1, 2, 2, true),
                    new Cast("flame_claw", 1, 2, 7, 1, false)};
                case 1 -> new Cast[]{new Cast("flame_claw", 1, 1, 3, 2, true),
                    new Cast("flame_claw", -1, 1, 4, 2, true)};
                default -> new Cast[]{new Cast("wind_strike", -1, 1, 1, 1, true),
                    new Cast("wind_strike", 1, 2, 6, 1, false)};
            };
            String prefix = pass == 2 ? "wind" : "scene" + pass;
            for (int t = -8; t <= 36; t++) {
                for (Cast cast : casts) cast.step(t);
                particles.fixedUpdate(DT);
                particles.update(DT);
                if (t == -4 || t == 0 || t == 10 || t == 16 || t == 26 || t == 33 || t == 36 || (pass == 2 && (t == 4 || t == 21))) {
                    compare(candidate, prefix + "-tick" + t);
                    if (t == 10) compare(candidate, prefix + "-paused");
                }
                if (pass == 0 && t == 0) profile(candidate, casts);
            }
            if (pass == 2) {
                // Exercise a material swap without changing the game catalog.
                var swapped = skillShaders.ribbon("flame_claw", "wind_strike");
                probe = new SceneRenderable() {
                    public float depth() { return 0; }
                    public RenderLayer layer() { return RenderLayer.BILLBOARD; }
                    public void render(RenderContext rc) {
                        var center = rc.project(0, 0);
                        float scale = rc.depthScale(0);
                        var pose = new RibbonPlacement(center.x - scale, center.y, 2 * scale, scale);
                        selected.skillShaders.drawRibbon(batch, swapped, pose, .4f);
                    }
                };
                compare(candidate, "swap");
                probe = null;
            }
            battle.dispose();
        }
        shaders.dispose();
        Gdx.app.exit();
    }
}
