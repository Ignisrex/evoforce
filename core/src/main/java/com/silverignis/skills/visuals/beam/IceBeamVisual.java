package com.silverignis.skills.visuals.beam;

import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.silverignis.render.*;
import com.silverignis.render.WorldRenderer.WorldMesh;
import com.silverignis.skills.visuals.AbstractSkillVisual;
import com.silverignis.skills.visuals.VisualState;

/** Two instances of the same tube. Equal origins preserve core-before-shell blending. */
public final class IceBeamVisual extends AbstractSkillVisual {
    private static final MeshState SURFACE = new MeshState(MeshState.Blend.ALPHA, true, false, MeshState.Cull.BACK);
    private final BeamMotion motion = new BeamMotion();
    private WorldMesh core, shell;

    @Override
    public void submit(WorldRenderer renderer, RenderContext rc, VisualState state, SceneRenderable sprite) {
        if (hasEnded() || !motion.sample(state, rc.alpha, .29f, .68f, 1.35f)) return;
        var resources = rc.skillShaders;
        ShaderProgram shader = resources.iceBeam();
        if (core == null || core.material().shader() != shader) {
            core = new WorldMesh(resources.cylinder(), layer(shader, false), motion.core);
            shell = new WorldMesh(resources.cylinder(), layer(shader, true), motion.shell);
        }
        if (rc.drawRoots) renderer.submit(core);
        if (rc.drawAttachments) renderer.submit(shell);
    }

    private MeshMaterial layer(ShaderProgram shader, boolean outer) {
        return new MeshMaterial(shader, SURFACE, program -> {
            program.setUniformf("u_shell", outer ? 1f : 0f);
            program.setUniformf("u_tiles", motion.tiles);
            program.setUniformf("u_opacity", motion.opacity);
        });
    }
}
