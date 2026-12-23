package com.silverignis.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.BufferUtils;
import com.silverignis.render.MeshMaterial;
import com.silverignis.render.MeshPrimitives;
import com.silverignis.render.MeshRenderer;
import com.silverignis.render.MeshState;

import java.util.Arrays;

import static com.badlogic.gdx.graphics.GL20.*;

/** Isolated desktop GL probes. Pixel coordinates are measured from the bottom left. */
public final class MeshRenderCheck extends ApplicationAdapter {
    private static final int W = 320, H = 180;
    private final MeshRenderer renderer = new MeshRenderer();
    private final Matrix4 world = new Matrix4();
    private FrameBuffer target;
    private SpriteBatch batch;
    private ShaderProgram program;
    private Texture white, pattern;
    private Mesh cylinder, dynamic, incompatible;
    private String initialMeshes;

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(W, H);
        config.disableAudio(true);
        new Lwjgl3Application(new MeshRenderCheck(), config);
    }

    private static Texture texture(boolean stripes) {
        Pixmap pixels = new Pixmap(8, 8, Pixmap.Format.RGBA8888);
        try {
            pixels.setColor(Color.WHITE);
            pixels.fill();
            if (stripes) {
                pixels.setColor(Color.CYAN);
                pixels.fillRectangle(0, 0, 4, 8);
            }
            return new Texture(pixels);
        } finally {
            pixels.dispose();
        }
    }

    @Override public void create() {
        target = new FrameBuffer(Pixmap.Format.RGBA8888, W, H, true);
        batch = new SpriteBatch();
        initialMeshes = Mesh.getManagedStatus();
        program = new ShaderProgram(Gdx.files.internal("shaders/mesh/textured.vert"),
            Gdx.files.internal("shaders/mesh/textured.frag"));
        if (!program.isCompiled()) throw new AssertionError(program.getLog());
        white = texture(false);
        pattern = texture(true);
        cylinder = MeshPrimitives.cylinder(32);
        dynamic = new Mesh(false, 6, 0, VertexAttribute.Position(), VertexAttribute.TexCoords(0));
        incompatible = new Mesh(true, 3, 0, VertexAttribute.Position());
        incompatible.setVertices(new float[9]);
    }

    private MeshMaterial solid(Color color) {
        return MeshMaterial.textured(program, MeshState.SOLID, white, color);
    }

    private static int[] state() {
        int[] keys = {GL_CURRENT_PROGRAM, GL_ACTIVE_TEXTURE, GL_TEXTURE_BINDING_2D, GL_FRAMEBUFFER_BINDING,
            GL_ARRAY_BUFFER_BINDING, GL_ELEMENT_ARRAY_BUFFER_BINDING,
            GL_DEPTH_TEST, GL_DEPTH_WRITEMASK, GL_DEPTH_FUNC, GL_CULL_FACE, GL_CULL_FACE_MODE, GL_FRONT_FACE,
            GL_BLEND, GL_BLEND_SRC_RGB, GL_BLEND_DST_RGB, GL_BLEND_SRC_ALPHA, GL_BLEND_DST_ALPHA,
            GL_BLEND_EQUATION_RGB, GL_BLEND_EQUATION_ALPHA};
        int[] result = new int[keys.length];
        var buffer = BufferUtils.newIntBuffer(16);
        for (int i = 0; i < keys.length; i++) {
            Gdx.gl.glGetIntegerv(keys[i], buffer);
            result[i] = buffer.get(0);
        }
        return result;
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void pixel(Pixmap image, int x, int y, int rgb) {
        int actual = image.getPixel(x, y) >>> 8;
        for (int shift = 0; shift <= 16; shift += 8) {
            if (Math.abs(((actual >> shift) & 255) - ((rgb >> shift) & 255)) > 2) {
                throw new AssertionError(String.format("(%d,%d) expected %06x got %06x", x, y, rgb, actual));
            }
        }
    }

    private void drawScene(Matrix4 camera) {
        float[] quad = {
            0,0,0,0,0,  1,0,0,1,0,  1,1,0,1,1,
            1,1,0,1,1,  0,1,0,0,1,  0,0,0,0,0
        };
        dynamic.setVertices(quad);
        MeshMaterial striped = MeshMaterial.textured(program, MeshState.SOLID, pattern, Color.WHITE);
        MeshMaterial glass = MeshMaterial.textured(program, MeshState.TRANSLUCENT,
            white, new Color(0, 1, 0, .5f));
        MeshMaterial frontCull = MeshMaterial.textured(program,
            new MeshState(MeshState.Blend.OPAQUE, true, true, MeshState.Cull.FRONT), white, Color.WHITE);

        batch.setProjectionMatrix(camera);
        batch.begin();
        batch.setColor(Color.YELLOW);
        batch.draw(white, 0, 0, W, 10);
        batch.flush();
        int[] before = state();
        batch.draw(white, 0, 10, W, 10);
        try (var draws = renderer.begin(camera, batch)) {
            // Both instances use one indexed cylinder and separate transforms/materials.
            draws.draw(cylinder, striped, world.setToTranslation(30, 145, -40).scale(260, 19, 19));
            draws.draw(cylinder, solid(Color.RED), world.setToTranslation(30, 89, -40)
                .rotate(Vector3.Z, 4).scale(230, 11, 11));
            draws.draw(dynamic, solid(Color.RED), world.setToTranslation(20, 12, -3).scale(90, 50, 1));
            // A later, more distant surface must lose the overlap.
            draws.draw(dynamic, solid(Color.BLUE), world.setToTranslation(70, 12, -6).scale(90, 50, 1));
            draws.draw(dynamic, glass, world.setToTranslation(30, 25, -1).scale(30, 30, 1));
            draws.draw(dynamic, glass, world.setToTranslation(120, 25, -1).scale(30, 30, 1));
            // Glass tests depth but leaves depth writes off.
            draws.draw(dynamic, solid(Color.GREEN), world.setToTranslation(130, 30, -2).scale(10, 10, 1));
            draws.draw(dynamic, frontCull, world.setToTranslation(170, 12, -2).scale(30, 50, 1));

            // Move the same dynamic buffer one local unit right and draw only its first triangle.
            for (int i = 0; i < quad.length; i += 5) quad[i]++;
            dynamic.updateVertices(0, quad);
            draws.draw(dynamic, striped, world.setToTranslation(180, 20, -3).scale(50, 40, 1), 0, 3);
            // The updated quad spans 1..2 locally. These two blends should produce equal RGB.
            var premultiplied = new MeshState(MeshState.Blend.PREMULTIPLIED, false, false, MeshState.Cull.NONE);
            var additive = new MeshState(MeshState.Blend.ADDITIVE, false, false, MeshState.Cull.NONE);
            draws.draw(dynamic, MeshMaterial.textured(program, premultiplied, white, new Color(.5f, 0, 0, .5f)),
                world.setToTranslation(270, 30, -1).scale(10, 20, 1));
            draws.draw(dynamic, MeshMaterial.textured(program, additive, white, new Color(1, 0, 0, .5f)),
                world.setToTranslation(290, 30, -1).scale(10, 20, 1));
            check(draws.drawCalls() == 11, "Unexpected mesh submission count");
        }
        check(Arrays.equals(before, state()), "GL state leaked across mesh group");
        check(batch.isDrawing(), "SpriteBatch stopped");
        batch.setColor(Color.MAGENTA);
        batch.draw(white, 280, 0, 40, 20);
        batch.end();

        // The failure path must also restore non-default state and leave borrowed resources usable.
        Gdx.gl.glActiveTexture(GL_TEXTURE1);
        before = state();
        try (var draws = renderer.begin(camera)) {
            draws.draw(cylinder, striped, world.setToTranslation(-500, 0, -10));
            draws.draw(incompatible, striped, world);
            throw new AssertionError("Accepted mesh without UVs");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("a_texCoord0"), expected.getMessage());
        }
        check(Arrays.equals(before, state()), "GL state leaked on rejected layout");
        Gdx.gl.glActiveTexture(GL_TEXTURE0);
        check(Gdx.gl.glGetError() == GL_NO_ERROR, "GL error during mesh submission");
    }

    private void perspective() {
        Gdx.gl.glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        var camera = new PerspectiveCamera(60, W, H);
        camera.position.set(0, 0, 5);
        camera.lookAt(0, 0, 0);
        camera.update();
        var material = solid(Color.GREEN);
        try (var draws = renderer.begin(camera.combined)) {
            draws.draw(cylinder, material, world.setToTranslation(-3, 0, 0).scale(2, .5f, .5f));
            draws.draw(cylinder, material, world.setToTranslation(1, 0, -5).scale(2, .5f, .5f));
        }
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, W, H);
        try {
            // Same radius at 5 and 10 units projects to about 16 and 8 pixels respectively.
            pixel(image, 98, 102, 0x00ff00);
            pixel(image, 191, 102, 0);
            pixel(image, 191, 95, 0x00ff00);
        } finally {
            image.dispose();
        }
    }

    @Override public void render() {
        var camera = new OrthographicCamera();
        camera.setToOrtho(false, W, H);
        target.begin();
        try {
            Gdx.gl.glDepthMask(true);
            Gdx.gl.glClearColor(0, 0, 0, 1);
            Gdx.gl.glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
            drawScene(camera.combined);
            Pixmap image = Pixmap.createFromFrameBuffer(0, 0, W, H);
            try {
                PixmapIO.writePNG(Gdx.files.absolute(System.getProperty("mesh.output")).child("probes.png"),
                    image, 3, true);
                pixel(image, 65, 145, 0x00ffff);
                pixel(image, 245, 145, 0xffffff);
                pixel(image, 230, 103, 0xff0000);
                pixel(image, 85, 16, 0xff0000);
                pixel(image, 45, 35, 0x808000);
                pixel(image, 125, 35, 0x008080);
                pixel(image, 135, 35, 0x00ff00);
                pixel(image, 185, 45, 0);
                pixel(image, 268, 28, 0xffffff);
                pixel(image, 238, 50, 0);
                pixel(image, 10, 15, 0xffff00);
                pixel(image, 300, 5, 0xff00ff);
                pixel(image, 285, 40, 0x800000);
                pixel(image, 305, 40, 0x800000);
            } finally {
                image.dispose();
            }
            perspective();
            check(Gdx.gl.glGetError() == GL_NO_ERROR, "Perspective draw failed");
        } finally {
            target.end();
        }
        Gdx.app.exit();
    }

    @Override public void dispose() {
        int stripes = pattern.getTextureObjectHandle(), pixel = white.getTextureObjectHandle();
        int handle = program.getHandle(), fbo = target.getFramebufferHandle();
        incompatible.dispose();
        dynamic.dispose();
        cylinder.dispose();
        pattern.dispose();
        white.dispose();
        program.dispose();
        check(initialMeshes.equals(Mesh.getManagedStatus()), "Mesh resources leaked");
        batch.dispose();
        target.dispose();
        check(!Gdx.gl.glIsTexture(stripes) && !Gdx.gl.glIsTexture(pixel), "Texture resources leaked");
        check(!Gdx.gl.glIsProgram(handle) && !Gdx.gl.glIsFramebuffer(fbo), "Program or framebuffer leaked");
        System.out.println("Mesh rendering checks passed");
    }
}
