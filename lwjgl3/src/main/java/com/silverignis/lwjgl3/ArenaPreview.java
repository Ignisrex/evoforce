package com.silverignis.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.silverignis.entities.Battlefield;
import com.silverignis.environment.BattlefieldDecor;
import com.silverignis.environment.CaveTheme;
import com.silverignis.environment.GameEnvironment;
import com.silverignis.render.WorldRenderer;
import org.lwjgl.opengl.GL;

import java.util.Arrays;

import static org.lwjgl.opengl.GL30.*;

/** Desktop harness for the same arena and panel geometry as PlayState. */
public final class ArenaPreview extends ApplicationAdapter {
    private final DesktopRenderTools rendering = new DesktopRenderTools();
    private final FitViewport viewport = new FitViewport(16, 9);
    private final boolean capture = Boolean.getBoolean("arena.capture");
    private final Battlefield battlefield;
    private GameEnvironment environment;
    private Texture wall;
    private Texture floor;
    private boolean panels;
    private BattlefieldDecor decor;
    private FrameBuffer resolved;

    private ArenaPreview() {
        var tiles = new Battlefield.PanelType[Battlefield.COLS][Battlefield.ROWS];
        for (var column : tiles) Arrays.fill(column, Battlefield.PanelType.NORMAL);
        battlefield = new Battlefield(tiles);
    }

    public static void main(String[] args) {
        ArenaPreview preview = new ArenaPreview();
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Crystal Cave  |  R reload   1 panels   F3 stats   F4 MSAA   F12 save   Esc exit");
        config.setWindowedMode(preview.capture ? 1920 : 1280, preview.capture ? 1080 : 720);
        config.setInitialVisible(!preview.capture);
        config.disableAudio(true);
        new Lwjgl3Application(preview, config);
    }

    @Override
    public void create() {
        wall = new Texture("cave_wall.png");
        floor = new Texture("cave_floor.png");
        environment = new GameEnvironment(viewport, CaveTheme.cave(wall, floor, null), new WorldRenderer());
        environment.loadCrystalCave();
        decor = new BattlefieldDecor(battlefield);
        panels = !capture;
    }

    @Override
    public void resize(int width, int height) {
        if (width == 0 || height == 0) return;
        viewport.update(width, height, true);
        environment.resize(width, height);
    }

    @Override
    public void render() {
        if (capture) {
            draw();
            save("cave");
            environment.update(2f);
            draw();
            save("spring-2s");
            environment.update(22f);
            draw();
            save("spring-loop");
            // Exercise reloading and returning from the shared overworld environment.
            environment.rebuild(CaveTheme.OVERWORLD_SEED);
            environment.loadCrystalCave();
            panels = true;
            environment.loadCrystalCave();
            draw();
            save("panels");
            decor.glow(0, 0);
            decor.glow(Battlefield.COLS - 1, Battlefield.ROWS - 1);
            draw();
            save("panel-glow");
            Gdx.app.exit();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) Gdx.app.exit();
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) panels = !panels;
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            try {
                environment.loadCrystalCave();
                BattlefieldDecor replacement = new BattlefieldDecor(battlefield);
                decor.dispose();
                decor = replacement;
            } catch (RuntimeException failure) {
                Gdx.app.error("Arena", "Reload failed, keeping last scene", failure);
            }
        }
        environment.update(Gdx.graphics.getDeltaTime());
        rendering.beginFrame();
        draw();
        rendering.endFrame();
        if (Gdx.input.isKeyJustPressed(Input.Keys.F12)) save("capture-" + System.currentTimeMillis());
    }

    private void draw() {
        int width = Gdx.graphics.getBackBufferWidth();
        int height = Gdx.graphics.getBackBufferHeight();
        if (width <= 0 || height <= 0) return;
        // The driver can force another sample count on the window. Resolve into
        // a single-sample target first, just as PlayState does before sprites.
        if (GL.getCapabilities().OpenGL30) {
            if (resolved == null || resolved.getWidth() != width || resolved.getHeight() != height) {
                if (resolved != null) resolved.dispose();
                resolved = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, true);
            }
            resolved.begin();
        }
        rendering.beginScene(width, height);
        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        environment.render(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        if (panels) decor.render(environment.camera());
        if (resolved != null) {
            rendering.resolveScene(resolved.getFramebufferHandle());
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0);
            glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL_COLOR_BUFFER_BIT, GL_NEAREST);
            resolved.end();
        }
    }

    private void save(String name) {
        int error = Gdx.gl.glGetError();
        if (error != GL20.GL_NO_ERROR) {
            throw new IllegalStateException("Arena render failed before " + name + " (GL error " + error + ")");
        }
        FileHandle file = Gdx.files.absolute(System.getProperty("arena.output")).child(name + ".png");
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0,
            Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            PixmapIO.writePNG(file, image, 6, true);
            Gdx.app.log("Arena", "Saved " + file);
        } finally {
            image.dispose();
        }
    }

    @Override
    public void dispose() {
        rendering.dispose();
        if (resolved != null) resolved.dispose();
        decor.dispose();
        environment.dispose();
        wall.dispose();
        floor.dispose();
    }
}
