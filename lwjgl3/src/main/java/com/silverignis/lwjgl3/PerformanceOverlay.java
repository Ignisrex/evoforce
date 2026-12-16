package com.silverignis.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.profiling.GL20Interceptor;
import com.badlogic.gdx.graphics.profiling.GLProfiler;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.TimeUtils;

import java.nio.Buffer;
import java.util.Locale;

/** Desktop GL20 counters are installed only while measuring the game's own drawing. */
final class PerformanceOverlay implements Disposable {
    private static final class Counters extends GL20Interceptor {
        final GL20 original;
        int triangles;
        int switches;
        int program;

        Counters(GL20 original) {
            super(new GLProfiler(Gdx.graphics), original);
            this.original = original;
        }

        @Override public void reset() {
            super.reset();
            triangles = switches = 0;
            program = -1;
        }

        // The stock profiler counts redundant glUseProgram calls as switches.
        @Override public void glUseProgram(int next) {
            if (next != program) switches++;
            program = next;
            super.glUseProgram(next);
        }

        private void countTriangles(int mode, int count) {
            triangles += switch (mode) {
                case GL_TRIANGLES -> count / 3;
                case GL_TRIANGLE_STRIP, GL_TRIANGLE_FAN -> Math.max(0, count - 2);
                default -> 0;
            };
        }

        @Override public void glDrawArrays(int mode, int first, int count) {
            countTriangles(mode, count);
            super.glDrawArrays(mode, first, count);
        }

        @Override public void glDrawElements(int mode, int count, int type, int offset) {
            countTriangles(mode, count);
            super.glDrawElements(mode, count, type, offset);
        }

        @Override public void glDrawElements(int mode, int count, int type, Buffer indices) {
            countTriangles(mode, count);
            super.glDrawElements(mode, count, type, indices);
        }
    }

    private Counters counters;
    private BitmapFont font;
    private SpriteBatch batch;
    private Texture pixel;
    private boolean visible;
    private long start;
    private int frames;
    private String values;

    private void create() {
        font = new BitmapFont();
        batch = new SpriteBatch();
        Pixmap white = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        white.setColor(1, 1, 1, 1);
        white.fill();
        pixel = new Texture(white);
        white.dispose();
        counters = new Counters(Gdx.gl20);
    }

    private static void install(GL20 gl) {
        Gdx.graphics.setGL20(gl);
        Gdx.gl = Gdx.gl20 = gl;
    }

    void begin() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            visible = !visible;
            start = TimeUtils.nanoTime();
            frames = 0;
            values = null;
        }
        if (!visible) return;
        if (counters == null) create();
        counters.reset();
        install(counters);
    }

    void end(String msaa) {
        if (!visible) return;
        install(counters.original);
        int w = Gdx.graphics.getBackBufferWidth();
        int h = Gdx.graphics.getBackBufferHeight();
        if (w <= 0 || h <= 0) return;
        long now = TimeUtils.nanoTime();
        double elapsed = (now - start) * 1e-6;
        frames++;
        if (values == null || elapsed >= 250) {
            double ms = values == null ? Gdx.graphics.getDeltaTime() * 1000 : elapsed / frames;
            values = String.format(Locale.ROOT, "%.2f ms\n%,d\n%,d\n%,d\n%,d",
                ms, counters.getDrawCalls(), counters.triangles, counters.switches, counters.getTextureBindings());
            start = now;
            frames = 0;
        }
        Gdx.gl.glViewport(0, 0, w, h);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, w, h);
        batch.begin();
        float x = w - 259, top = h - 72;
        batch.setColor(.025f, .05f, .09f, .91f);
        batch.draw(pixel, x, top - 158, 242, 158);
        batch.setColor(.3f, .9f, .94f, 1);
        batch.draw(pixel, x, top - 158, 3, 158);
        font.setColor(.45f, .94f, 1, 1);
        font.draw(batch, "F3   STATS", x + 14, top - 12);
        font.draw(batch, w + " x " + h, x + 14, top - 12, 214, Align.right, false);
        font.setColor(1, 1, 1, 1);
        font.draw(batch, "Frame time\nDraw calls\nTriangles\nShader switches\nTexture binds", x + 14, top - 35);
        font.draw(batch, values, x + 14, top - 35, 214, Align.right, false);
        font.setColor(.45f, .94f, 1, 1);
        font.draw(batch, "F4   MSAA", x + 14, top - 133);
        font.draw(batch, msaa, x + 14, top - 133, 214, Align.right, false);
        batch.end();
    }

    @Override
    public void dispose() {
        if (counters == null) return;
        if (Gdx.gl20 == counters) install(counters.original);
        batch.dispose();
        font.dispose();
        pixel.dispose();
    }
}
