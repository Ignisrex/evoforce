package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;

/** Draw borrowed resources in place in the sorted SpriteBatch pass. */
final class BillboardRibbon {
    private final Matrix4 combined = new Matrix4();

    void draw(SpriteBatch batch, RibbonMesh mesh, RibbonMaterial material, RibbonPlacement placement, float time) {
        // Keep the battle framebuffer, viewport and projection. SpriteBatch.end flushes
        // the attached sprites and begin rebinds the previous shader and matrices.
        combined.set(batch.getProjectionMatrix()).mul(batch.getTransformMatrix());
        batch.end();
        GL20 gl = Gdx.gl;
        boolean cull = gl.glIsEnabled(GL20.GL_CULL_FACE);
        try {
            if (cull) gl.glDisable(GL20.GL_CULL_FACE);
            gl.glDepthMask(false);
            gl.glEnable(GL20.GL_BLEND);
            var program = material.bind(time);
            program.setUniformMatrix("u_projTrans", combined);
            program.setUniformf("u_placement", placement.x(), placement.y(), placement.span(), placement.scale());
            mesh.render(program);
        } finally {
            if (cull) gl.glEnable(GL20.GL_CULL_FACE);
            gl.glDisable(GL20.GL_BLEND);
            batch.begin();
        }
    }
}
