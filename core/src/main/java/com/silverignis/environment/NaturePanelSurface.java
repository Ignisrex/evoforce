package com.silverignis.environment;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.silverignis.entities.Battlefield;
import com.silverignis.environment.panels.nature.NatureBatch;
import com.silverignis.environment.panels.nature.NatureLayout;
import com.silverignis.environment.panels.nature.NatureMotion;
import com.silverignis.particles.Anchor;
import com.silverignis.particles.Channel;
import com.silverignis.particles.EffectDef;
import com.silverignis.particles.EmitterHandle;
import com.silverignis.particles.Vfx;

import java.util.SplittableRandom;

/** Coalesce changes from PanelSurfaces.syncTiles into a single rebuild before drawing. */
public class NaturePanelSurface extends PanelSurface {
    private final NatureLayout layout;
    private final NatureBatch batch;
    private final ShaderProgram shader;
    private final NatureMotion motion = new NatureMotion();
    private final EmitterHandle[][] pollen = new EmitterHandle[Battlefield.COLS][Battlefield.ROWS];
    private final EffectDef motes = Vfx.naturePollen();
    private final EffectDef wilt = Vfx.natureWilt();
    private float lastTime;
    private boolean dirty = true;

    public NaturePanelSurface() {
        super(Battlefield.PanelType.NATURE);
        Long seed = Long.getLong("evoforce.natureSeed");
        layout = new NatureLayout(seed != null ? seed : new SplittableRandom().nextLong());
        batch = new NatureBatch();
        shader = ShaderPanelSurface.load("nature");
    }

    private static Anchor anchor(int col, int row) {
        return Anchor.at(Battlefield.floorX(col), .14f, Battlefield.floorZ(row));
    }

    @Override public void tileGained(int col, int row) {
        dirty = true;
        // Stagger the continuous emitters so a whole column doesn't sparkle in unison.
        float rate = .64f + .36f * ((col * 13 + row * 7) % 31) / 30f;
        pollen[col][row] = motes.play(host.particles(), anchor(col, row), () -> rate, Channel.COMBAT);
    }

    @Override public void tileLost(int col, int row) {
        dirty = true;
        pollen[col][row].stop();
        pollen[col][row] = null;
        wilt.play(host.particles(), anchor(col, row), Channel.COMBAT);
    }

    @Override public void render(Camera cam) {
        dirty |= motion.update(host.battlefield(), host.time() - lastTime);
        lastTime = host.time();
        if (dirty) {
            batch.rebuild(layout.generate(host.battlefield(), motion));
            dirty = false;
        }
        shader.bind();
        host.commonUniforms(shader, cam);
        float[] heights = motion.heights();
        shader.setUniform1fv("u_growth[0]", heights, 0, heights.length);
        batch.draw(shader);
    }

    @Override public void dispose() {
        for (EmitterHandle[] column : pollen) {
            for (EmitterHandle handle : column) if (handle != null) handle.stop();
        }
        shader.dispose();
        batch.dispose();
    }
}
