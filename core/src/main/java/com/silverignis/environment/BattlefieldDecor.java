package com.silverignis.environment;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.silverignis.render.RenderContext;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.model.MeshPart;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.entities.Battlefield;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.scene.SceneAsset;

/** One shared panel mesh. Elemental surfaces draw over its flat center. */
public final class BattlefieldDecor implements Disposable {
    private static final float DECAY_PER_SEC = 4f;

    private final Battlefield battlefield;
    private final SceneAsset asset;
    private final MeshPart panel;
    private final ShaderProgram shader;
    private final float[][] glow = new float[Battlefield.COLS][Battlefield.ROWS];

    private final float[][] warning = new float[Battlefield.COLS][Battlefield.ROWS];
    private final float[] quad = new float[20];

    public BattlefieldDecor(Battlefield battlefield) {
        this.battlefield = battlefield;
        asset = new GLBLoader().load(Gdx.files.internal("models/panels/battle_panel.glb"));
        try {
            var parts = asset.scene.model.meshParts;
            if (parts.size != 1) throw new IllegalArgumentException("Expected one battle panel mesh part");
            panel = parts.first();
            shader = ShaderPanelSurface.load("base");
        } catch (RuntimeException failure) {
            asset.dispose();
            throw failure;
        }
    }

    public void glow(int col, int row) {
        if (col < 0 || col >= Battlefield.COLS || row < 0 || row >= Battlefield.ROWS) return;
        glow[col][row] = 1f;
    }

    public void update(float delta) {
        for (float[] column : warning) java.util.Arrays.fill(column, 0f);
        float decay = DECAY_PER_SEC * delta;
        for (float[] column : glow) {
            for (int r = 0; r < column.length; r++) {
                column[r] = Math.max(0f, column[r] - decay);
            }
        }
    }

    public void render(Camera camera) {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        shader.bind();
        shader.setUniformMatrix("u_projTrans", camera.combined);
        panel.mesh.bind(shader);
        for (int c = 0; c < Battlefield.COLS; c++) {
            float side = battlefield.isPlayerSide(c) ? 0f : 1f;
            for (int r = 0; r < Battlefield.ROWS; r++) {
                shader.setUniformf("u_cell", Battlefield.floorX(c), Battlefield.floorZ(r), side, warning[c][r] > 0f ? 0f : glow[c][r]);
                panel.render(shader, false);
            }
        }
        panel.mesh.unbind(shader);
    }

    public void warn(int col, int row, float strength) {
        if (col < 0 || col >= Battlefield.COLS || row < 0 || row >= Battlefield.ROWS) return;
        warning[col][row] = Math.max(warning[col][row], strength);
    }

    /** Above elemental surfaces, below actors. Project each corner to follow the panel perspective. */
    public void renderWarnings(RenderContext rc, Texture pixel) {
        for (int c = 0; c < Battlefield.COLS; c++) {
            for (int r = 0; r < Battlefield.ROWS; r++) {
                float t = warning[c][r];
                if (t <= 0f) continue;
                float color = Color.toFloatBits(1f, 0.286f + 0.11f * t, 0.208f + 0.043f * t, 0.74f * t);
                corner(rc, 0, c - .47f, r - .46f, color);
                corner(rc, 5, c - .47f, r + .46f, color);
                corner(rc, 10, c + .47f, r + .46f, color);
                corner(rc, 15, c + .47f, r - .46f, color);
                rc.batch.draw(pixel, quad, 0, quad.length);
            }
        }
    }

    private void corner(RenderContext rc, int offset, float col, float row, float color) {
        var point = rc.tileWorld(col, row);
        quad[offset] = point.x;
        quad[offset + 1] = point.y;
        quad[offset + 2] = color;
        quad[offset + 3] = quad[offset + 4] = 0.5f;
    }

    @Override public void dispose() {
        shader.dispose();
        asset.dispose();
    }
}
