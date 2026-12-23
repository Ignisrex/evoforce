package com.silverignis.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.GLFrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.profiling.GLProfiler;
import com.badlogic.gdx.math.MathUtils;
import com.silverignis.Main;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.Channel;
import com.silverignis.render.RenderContext;
import com.silverignis.render.MeshMaterial;
import com.silverignis.render.MeshPrimitives;
import com.silverignis.render.MeshState;
import com.badlogic.gdx.math.Matrix4;
import com.silverignis.skills.SkillInstance;
import com.silverignis.skills.SkillContext;
import com.silverignis.screens.GameScreen;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.AbstractSkillVisual;
import com.silverignis.skills.visuals.VisualClock;
import com.silverignis.skills.visuals.draw.RibbonStroke;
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
    private boolean ran;
    private AbstractSkillVisual probe;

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

        // The script drives events directly so it never sets SkillInstance's first-tick flag.
        @Override public void submit(WorldRenderer renderer, RenderContext rc) {
            scene.submit(renderer, rc);
            if (!visual.isDone()) visual.submit(renderer, rc, state, this);
            if (probe != null && hit) probe.submit(renderer, rc, state, this);
        }

        void interrupt() {
            visual.onEvent(VisualEvent.Lifecycle.INTERRUPTED, state, particles);
            visual.onEvent(VisualEvent.Lifecycle.END, state, particles);
            visual.transferTo(scene);
        }

        public float depth() { return Battlefield.floorZ(state.row); }
    }

    private void draw() {
        rendering.beginFrame();
        battle.playState.render(batch);
        rendering.endFrame();
        if (Gdx.gl.glGetError() != GL20.GL_NO_ERROR) throw new AssertionError("GL error");
    }

    private int capture(String name) {
        return Arrays.hashCode(pixels(name));
    }

    private byte[] pixels(String name) {
        draw();
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, viewport.getScreenWidth(), viewport.getScreenHeight());
        try {
            if (name != null) PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("claw.output"))
                .child(name + "-mesh.png"), image, 3, true);
            var buffer = image.getPixels();
            byte[] copy = new byte[buffer.remaining()];
            buffer.get(copy);
            return copy;
        } finally {
            image.dispose();
        }
    }

    private void compare(String name, boolean checkLayers) {
        int tolerance = rendering.msaa().samples > 0 ? 1 : 0;
        byte[] both = pixels(name);
        if (different(both, pixels(null), tolerance)) {
            throw new AssertionError("Unstable snapshot " + name + " " + rendering.msaa());
        }
        if (!checkLayers) return;
        try {
            renderContext.drawAttachments = false;
            byte[] blade = pixels(null);
            renderContext.drawRoots = false;
            if (!different(blade, pixels(null), tolerance) || (probe == null && !different(blade, both, tolerance))) {
                throw new AssertionError("Missing layer " + name + " " + rendering.msaa());
            }
        } finally {
            renderContext.drawAttachments = renderContext.drawRoots = true;
        }
    }

    // MSAA resolve can round a channel by one level between identical draws.
    private static boolean different(byte[] a, byte[] b, int tolerance) {
        if (a.length != b.length) return true;
        for (int i = 0; i < a.length; i++) {
            if (Math.abs((a[i] & 255) - (b[i] & 255)) > tolerance) return true;
        }
        return false;
    }

    private void checkOcclusion() {
        var cover = MeshPrimitives.quads(1);
        try {
            float gray = com.badlogic.gdx.graphics.Color.GRAY.toFloatBits();
            cover.setVertices(new float[]{
                -2, -2, 0, gray, 0, 0,  2, -2, 0, gray, 1, 0,
                 2,  2, 0, gray, 1, 1, -2,  2, 0, gray, 0, 1
            });
            var camera = environment.camera();
            var transform = new Matrix4().setToLookAt(camera.direction, camera.up).tra()
                .setTranslation(camera.position).translate(0, 0, -1);
            var material = new MeshMaterial(renderContext.sprites.shader(), MeshState.SOLID, program -> {
                generated.pixel().bind(0);
                program.setUniformi("u_texture", 0);
            });
            var blocker = new WorldRenderer.WorldMesh(cover, material, transform);
            worldRenderer.submit(blocker);
            int covered = capture(null);
            renderContext.drawRoots = renderContext.drawAttachments = false;
            worldRenderer.submit(blocker);
            if (covered != capture(null)) throw new AssertionError("Strike leaked through foreground geometry");
        } finally {
            renderContext.drawRoots = renderContext.drawAttachments = true;
            cover.dispose();
        }
    }

    private void checkRelease(String skill) {
        var cast = new Cast(skill, 1, 1, 3, 1, true);
        for (int t = -8; t < -3; t++) cast.step(t);
        cast.interrupt();
        int stopped = capture(null);
        renderContext.drawRoots = renderContext.drawAttachments = false;
        if (capture(null) != stopped) throw new AssertionError("Interrupted windup still visible");
        renderContext.drawRoots = renderContext.drawAttachments = true;

        var active = new Cast(skill, 1, 1, 3, 1, true);
        for (int t = -8; t <= 0; t++) active.step(t);
        checkOcclusion();
        int held = capture(null);
        active.interrupt();
        if (capture(null) != held) throw new AssertionError("Release changed strike placement");
        compare(skill + "-tail", true);
        for (int t = 1; t <= 60; t++) active.step(t);
        int ended = capture(null);
        renderContext.drawRoots = renderContext.drawAttachments = false;
        if (capture(null) != ended) throw new AssertionError("Strike tail did not expire");
        renderContext.drawRoots = renderContext.drawAttachments = true;
    }

    private void profile() {
        var profiler = new GLProfiler(Gdx.graphics);
        profiler.enable();
        var memory = ManagementFactory.getPlatformMXBean(com.sun.management.ThreadMXBean.class);
        long[] times = new long[SAMPLES];
        long bytes = 0;
        int calls = 0, flushes = 0, switches = 0, particleDraws = 0;
        for (int i = -30; i < SAMPLES; i++) {
            profiler.reset();
            int before = batch.totalRenderCalls;
            long alloc = memory.getCurrentThreadAllocatedBytes();
            long start = System.nanoTime();
            draw();
            Gdx.gl.glFinish();
            if (i < 0) continue;
            times[i] = System.nanoTime() - start;
            bytes += memory.getCurrentThreadAllocatedBytes() - alloc;
            calls += profiler.getDrawCalls();
            particleDraws += particleBatch.drawCalls();
            switches += profiler.getShaderSwitches();
            flushes += batch.totalRenderCalls - before;
        }
        profiler.disable();
        Arrays.sort(times);
        System.out.printf("mesh p50=%.3fms p95=%.3fms draws=%d spriteFlushes=%d shaderBinds=%d bytes/frame=%d particles=%d particleDraws=%d msaa=%s%n",
            times[49]/1e6, times[94]/1e6, calls/SAMPLES, flushes/SAMPLES, switches/SAMPLES, bytes/SAMPLES,
            particleBatch.size(), particleDraws/SAMPLES, rendering.msaa());
    }

    private record Resources(String meshes, int textures, int shaders, String buffers) {
        static Resources current() {
            return new Resources(Mesh.getManagedStatus(), Texture.getNumManagedTextures(),
                ShaderProgram.getNumManagedShaderPrograms(), GLFrameBuffer.getManagedStatus());
        }
    }

    // Recreate a battle with live attachments and particles. Compare after the first
    // cycle so session caches can warm up, including the first WorldSprites page.
    private void checkBattleLifetime() {
        var original = rendering.msaa();
        Resources warmed = null;
        try {
            for (int cycle = 0; cycle < 3; cycle++) {
                MathUtils.random.setSeed(42);
                battle = new GameScreen(this, new java.util.Random(42));
                try {
                    particles.clear(Channel.COMBAT);
                    particles.seed(42);
                    var cast = new Cast("flame_claw", 1, 1, 3, 2, true);
                    for (int t = -8; t <= 0; t++) {
                        cast.step(t);
                        particles.fixedUpdate(DT);
                        particles.update(DT);
                    }
                    for (var mode : rendering.supportedModes()) {
                        rendering.setMsaa(mode);
                        resize(960, 540);
                        draw();
                        resize(1280, 720);
                        compare(null, true);
                        if (mode != rendering.msaa()) throw new AssertionError("Unexpected MSAA fallback");
                    }
                } finally {
                    battle.dispose();
                    particles.clear(Channel.COMBAT);
                }
                var current = Resources.current();
                if (warmed != null && !warmed.equals(current)) {
                    throw new AssertionError("Battle resource drift: " + warmed + " -> " + current);
                }
                warmed = current;
            }
            System.out.println("Battle lifetime verified " + warmed);
        } finally {
            rendering.setMsaa(original);
        }
    }

    @Override public void render() {
        if (ran) return;
        ran = true;
        for (int pass = 0; pass < 3; pass++) {
            MathUtils.random.setSeed(42);
            battle = new GameScreen(this, new java.util.Random(42));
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
                    compare(prefix + "-tick" + t, t == 0);
                    if (t == 10) compare(prefix + "-paused", false);
                }
                if (pass == 0 && t == 0) profile();
            }
            if (pass == 2) {
                // Exercise a material swap without changing the game catalog.
                var swapped = skillShaders.ribbon("flame_claw", "wind_strike");
                probe = new AbstractSkillVisual() {{
                    var clock = clock(VisualClock.Policy.MANUAL, 60);
                    clock.seekFrame(4);
                    var group = compose(0);
                    float span = renderContext.depthScale(0) / (renderContext.project(1, 0).x - renderContext.project(0, 0).x);
                    group.add(new RibbonStroke(renderContext::placeRibbon, swapped, clock, 4, 10, -span, span, 0), 0);
                    group.start();
                }};
                compare("swap", true);
                probe.cancel();
                probe = null;
            }
            if (pass != 1) checkRelease(pass == 0 ? "flame_claw" : "wind_strike");
            battle.dispose();
        }
        checkBattleLifetime();
        Gdx.app.exit();
    }
}
