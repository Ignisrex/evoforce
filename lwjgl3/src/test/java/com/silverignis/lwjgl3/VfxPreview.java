package com.silverignis.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.render.CombatSpace;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.silverignis.Main;
import com.silverignis.entities.Battlefield;
import com.silverignis.screens.GameScreen;

/** Desktop-only workbench. Run lwjgl3:vfxPreview, or add -PvfxCheck for hidden verification. */
public final class VfxPreview extends Main {
    static final int WIDTH = 1440, HEIGHT = 900;
    static final int X = 24, Y = 206, W = 1056, H = 594;
    static final float[] SPEEDS = {.1f, .25f, .5f, 1, 2};
    private static final boolean CHECK = Boolean.getBoolean("vfx.check");
    private static final String OUTPUT = System.getProperty("vfx.output");
    final FitViewport ui = new FitViewport(WIDTH, HEIGHT);
    final Vector2 pointer = new Vector2();
    private GameScreen battle;
    private PreviewPanel panel;
    SkillReplay replay;
    boolean playing = !CHECK, loop = true, bloom = true;
    boolean showAnchors;
    int speed = 2;
    private double remainder;
    private boolean dragging;
    String notice = "";
    private float noticeTime;

    private VfxPreview() { super(new DesktopRenderTools()); }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Evoforce  /  VFX Preview");
        config.setInitialVisible(!CHECK);
        config.setWindowedMode(WIDTH, HEIGHT);
        config.setWindowSizeLimits(960, 600, -1, -1);
        config.setPreferencesConfig(OUTPUT + "/prefs/", Files.FileType.Absolute);
        config.useVsync(!CHECK);
        config.setForegroundFPS(120);
        new Lwjgl3Application(new VfxPreview(), config);
    }

    @Override public void create() {
        super.create();
        battle = new GameScreen(this);
        setScreen(battle);
        // Keep a neutral, stationary field behind the isolated cast.
        for (int col = 0; col < Battlefield.COLS; col++) {
            battle.encounter.battleState().battlefield.setColumn(col, Battlefield.PanelType.NORMAL);
        }
        replay = new SkillReplay(this);
        panel = new PreviewPanel(this);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean keyDown(int key) {
                switch (key) {
                    case Keys.A -> showAnchors = !showAnchors;
                    case Keys.SPACE -> toggle();
                    case Keys.LEFT -> scrub(replay.frame - 1);
                    case Keys.RIGHT -> scrub(replay.frame + 1);
                    case Keys.HOME -> scrub(0);
                    case Keys.END -> scrub(replay.last());
                    case Keys.C -> scrub(replay.contact());
                    case Keys.R -> restart();
                    case Keys.L -> loop = !loop;
                    case Keys.F5 -> reload();
                    case Keys.NUM_1 -> select("wind_strike");
                    case Keys.NUM_2 -> select("flame_claw");
                    case Keys.NUM_3 -> select("ice_beam");
                    case Keys.ESCAPE -> Gdx.app.exit();
                    default -> { return false; }
                }
                return true;
            }

            @Override public boolean touchDown(int x, int y, int id, int button) {
                ui.unproject(pointer.set(x, y));
                dragging = panel.onTrack(pointer);
                if (dragging) panel.seek(pointer.x);
                else panel.click(pointer);
                return true;
            }

            @Override public boolean touchDragged(int x, int y, int id) {
                if (dragging) panel.seek(ui.unproject(pointer.set(x, y)).x);
                return dragging;
            }

            @Override public boolean touchUp(int x, int y, int id, int button) {
                dragging = false;
                return true;
            }
        });
    }

    @Override public void resize(int width, int height) {
        if (width < 1 || height < 1 || viewport == null) return;
        ui.update(width, height, true);
        float scale = ui.getScreenWidth() / (float) WIDTH;
        int w = Math.round(W * scale), h = Math.round(H * scale);
        viewport.setScreenBounds(ui.getScreenX() + Math.round(X * scale),
            ui.getScreenY() + Math.round(Y * scale), w, h);
        viewport.apply(true);
        if (vfxManager != null) vfxManager.resize(w, h);
        if (environment != null) environment.resize(w, h);
    }

    void select(String id) {
        replay.skill = session.skills.get(id);
        replay.hitstop = replay.skill.getHit().hitstop();
        replay.frame = replay.contact();
        rebuild();
    }

    void rebuild() {
        replay.col = Math.clamp(replay.col, replay.dir > 0 ? 1 : 0, replay.dir > 0 ? Battlefield.COLS - 1 : Battlefield.COLS - 2);
        replay.rebuild();
        remainder = 0;
    }

    void scrub(int frame) {
        playing = false;
        remainder = 0;
        replay.seek(frame);
    }

    void toggle() {
        if (!playing && replay.frame == replay.last()) replay.seek(0);
        playing = !playing;
    }

    void restart() {
        scrub(0);
        playing = true;
    }

    void reload() {
        try {
            skillShaders.reloadEffect(replay.skill.getId());
            notice = "Shader reloaded";
        } catch (RuntimeException failure) {
            Gdx.app.error("VFX", "Compile failed. Keeping previous shader.", failure);
            notice = "Compile failed - see console";
        }
        noticeTime = 4;
    }

    private void advance(float delta) {
        if (!playing) return;
        remainder += Math.min(delta, .2f) * SPEEDS[speed] * 60;
        while (remainder >= 1) {
            remainder--;
            if (replay.frame < replay.last()) replay.seek(replay.frame + 1);
            else if (loop) replay.seek(0);
            else {
                playing = false;
                remainder = 0;
                break;
            }
        }
    }

    @Override public void render() {
        if (panel == null || Gdx.graphics.getWidth() < 1 || Gdx.graphics.getHeight() < 1) return;
        if (CHECK) {
            verify();
            Gdx.app.exit();
            return;
        }
        float delta = Gdx.graphics.getDeltaTime();
        advance(delta);
        noticeTime -= delta;
        if (noticeTime <= 0) notice = "";
        draw();
    }

    private void draw() {
        ui.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        rendering.beginFrame();
        bloomEffect.setBloomIntensity(bloom ? .72f : 0);
        battle.playState.renderScene(batch, replay.showParticles ? replay.particles : null, replay::submitWorld);
        ui.apply();
        panel.draw();
        rendering.endFrame();
    }

    private int capture(String name) {
        draw();
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            if (name != null) PixmapIO.writePNG(Gdx.files.absolute(OUTPUT).child(name + ".png"), image, 3, true);
            if (Gdx.gl.glGetError() != GL20.GL_NO_ERROR) throw new AssertionError("Preview GL error");
            return image.getPixels().hashCode();
        } finally {
            image.dispose();
        }
    }

    private void checkStrikePlanes() {
        for (String name : new String[]{"flame_claw", "wind_strike"}) {
            var bounds = skillShaders.ribbon(name, name).geometry().bounds();
            for (int row = 0; row < Battlefield.ROWS; row++) {
                float z = Battlefield.floorZ(row);
                for (int facing : new int[]{-1, 1}) {
                    float x = facing * -2;
                    var plane = new Matrix4();
                    float span = renderContext.placeRibbon(plane, x, x + facing * 2, z, bounds.minY()).span();
                    for (float u : new float[]{bounds.minX(), bounds.maxX()}) {
                        for (float height : new float[]{bounds.minY(), bounds.maxY()}) {
                            var point = new Vector3(u * span, height, 0).mul(plane);
                            var projected = renderContext.project(point.x, point.y, point.z, new Vector2());
                            var expected = renderContext.project(x + u * facing * 2, z);
                            expected.y += height * renderContext.depthScale(z);
                            if (point.y <= 0 || !projected.epsilonEquals(expected, .0001f)) {
                                throw new AssertionError("Strike plane drift " + name + " " + row);
                            }
                        }
                    }
                }
            }
        }
    }

    private void checkProjection() {
        var position = new Vector3();
        var expected = new Vector3();
        var projected = new Vector2();
        for (int row = 0; row < Battlefield.ROWS; row++) {
            for (int col = 0; col < Battlefield.COLS; col++) {
                CombatSpace.tileCenter(col, row, position);
                renderContext.project(position.x, 0, position.z, projected);
                if (!projected.epsilonEquals(renderContext.tileWorld(col, row), .00001f)) {
                    throw new AssertionError("Floor projection changed");
                }
                float floorY = projected.y;
                for (int facing : new int[]{-1, 1}) {
                    CombatSpace.castOrigin(col, row, facing, position);
                    renderContext.project(position.x, position.y, position.z, projected);
                    expected.set(position).prj(environment.camera().combined);
                    float x = (expected.x + 1) * viewport.getWorldWidth() / 2;
                    float y = (expected.y + 1) * viewport.getWorldHeight() / 2;
                    if (projected.y <= floorY || !projected.epsilonEquals(x, y, .00001f)) {
                        throw new AssertionError("Cast projection at " + position);
                    }
                }
            }
        }
    }

    private int battlefieldHash() {
        draw();
        // Exclude the inspector, whose toggle colors also change between samples.
        Pixmap field = Pixmap.createFromFrameBuffer(viewport.getScreenX(), viewport.getScreenY(),
            viewport.getScreenWidth(), viewport.getScreenHeight());
        try {
            return field.getPixels().hashCode();
        } finally {
            field.dispose();
        }
    }

    private void checkBeamLayers() {
        int gathering = replay.contact() / 4;
        for (int frame : new int[]{gathering, replay.contact()/2, replay.contact()*3/4, replay.contact()-3, replay.contact()-2, replay.contact() - 1, replay.contact(),
            replay.contact() + 1, replay.contact() + 14, replay.recovery() - 1, replay.recovery()}) {
            scrub(frame);
            boolean chargingOrFiring = frame < replay.recovery();
            capture((replay.extendedWindup ? "beam-long-" : "beam-stage-") + frame);
            int both = battlefieldHash();
            if (frame == gathering || frame == replay.contact() + 14 || frame == replay.recovery()) {
                replay.showParticles = false;
                int noMotes = battlefieldHash();
                replay.showParticles = true;
                if (noMotes == both) throw new AssertionError("Missing beam motes at frame " + frame);
            }
            renderContext.drawAttachments = false;
            int core = battlefieldHash();
            renderContext.drawRoots = false;
            int neither = battlefieldHash();
            renderContext.drawRoots = renderContext.drawAttachments = true;
            boolean accents = (frame >= replay.contact() && chargingOrFiring) || frame < .6f * replay.contact();
            if ((both != core) != accents || (core != neither) != chargingOrFiring) {
                throw new AssertionError("Beam layer visibility on frame " + frame);
            }
        }
    }

    private void checkGuard(boolean expected) {
        int visible = battlefieldHash();
        replay.showGuard = false;
        int hidden = battlefieldHash();
        replay.showGuard = true;
        if ((visible != hidden) != expected) {
            throw new AssertionError("Guard visibility " + replay.outcome + " at " + replay.frame);
        }
    }

    private void verify() {
        checkProjection();
        checkStrikePlanes();
        WorldPassCheck.run(this, battle.playState);
        for (String id : new String[]{"ice_beam", "wind_strike", "flame_claw"}) {
            select(id);
            reload();
            if (!notice.equals("Shader reloaded")) throw new AssertionError(notice);
            notice = "";
            if (replay.beam()) {
                replay.extendedWindup = true;
                rebuild();
                checkBeamLayers();
                replay.extendedWindup = false;
                rebuild();
                checkBeamLayers();
                int initialDir = replay.dir;
                int initialCol = replay.col;
                int initialRow = replay.row;
                for (int facing : new int[]{-1, 1}) {
                    replay.dir = facing;
                    replay.col = facing > 0 ? 1 : Battlefield.COLS - 2;
                    for (int row = 0; row < Battlefield.ROWS; row++) {
                        replay.row = row;
                        rebuild();
                        scrub(replay.contact()/2);
                        capture("beam-orb-" + facing + "-" + row);
                    }
                    replay.row = initialRow;
                    rebuild();
                    scrub(replay.contact() + 14);
                    capture("beam-reach-" + facing);
                }
                replay.dir = initialDir;
                replay.col = initialCol;
                rebuild();
            }
            for (var outcome : SkillReplay.Outcome.values()) {
                replay.outcome = outcome;
                replay.dir = outcome == SkillReplay.Outcome.PARRY ? -1 : 1;
                rebuild();
                scrub(replay.contact() + 2);
                int first = capture(id + "-" + outcome);
                scrub(0);
                scrub(replay.contact() + 2);
                if (first != capture(null)) throw new AssertionError("Replay diverged for " + id + " " + outcome);
                checkGuard(outcome == SkillReplay.Outcome.BLOCK || outcome == SkillReplay.Outcome.PARRY
                    || outcome == SkillReplay.Outcome.BREAK);
                if (outcome == SkillReplay.Outcome.BREAK) {
                    scrub(replay.contact() + 10);
                    checkGuard(true);
                    scrub(replay.contact() + 20);
                    checkGuard(false);
                }
                scrub(replay.last());
                checkGuard(false);
                if (replay.particles.liveCount() != 0) throw new AssertionError("Particles survived tail");
            }
        }
        var input = Gdx.input.getInputProcessor();
        input.keyDown(Keys.C);
        input.keyDown(Keys.RIGHT);
        if (replay.frame != replay.contact() + 1 || playing) throw new AssertionError("Step");
        input.keyDown(Keys.END);
        input.keyDown(Keys.SPACE);
        advance(.05f);
        if (replay.frame != 1) throw new AssertionError("Restart at half speed");
        panel.seek(1392);
        if (playing || replay.frame != replay.last()) throw new AssertionError("Scrub");
        panel.click(new Vector2(1160, 340));
        if (renderContext.drawRoots) throw new AssertionError("Hide blade");
        panel.click(new Vector2(1320, 250));
        if (!renderContext.drawRoots) throw new AssertionError("Reset layers");
        replay.outcome = SkillReplay.Outcome.HIT;
        replay.hitstop = 0;
        input.keyDown(Keys.A);
        if (!showAnchors) throw new AssertionError("Anchor toggle");
        for (int dir : new int[]{1, -1}) {
            replay.dir = dir;
            replay.col = dir > 0 ? Battlefield.COLS - 1 : 0;
            rebuild();
            scrub(replay.contact());
            capture("anchors-edge-" + dir);
        }
        replay.col = 4;
        replay.dir = 1;
        rebuild();
        capture("anchors");
        panel.click(new Vector2(1050, 850));
        if (showAnchors) throw new AssertionError("Anchor button");
        System.out.println("Preview replay checks passed");
    }

    @Override public void dispose() {
        if (replay != null) replay.close();
        if (panel != null) panel.dispose();
        super.dispose();
    }
}
