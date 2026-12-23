package com.silverignis.render;

import com.badlogic.gdx.graphics.GL20;

import static com.badlogic.gdx.graphics.GL20.*;

/** Raster policy for a mesh draw. The caller determines draw order and owns the target. */
public record MeshState(Blend blend, boolean depthTest, boolean depthWrite, Cull cull) {
    public enum Blend { OPAQUE, ALPHA, PREMULTIPLIED, ADDITIVE }
    public enum Cull { NONE, BACK, FRONT }

    public static final MeshState SOLID = new MeshState(Blend.OPAQUE, true, true, Cull.BACK);
    public static final MeshState TRANSLUCENT = new MeshState(Blend.ALPHA, true, false, Cull.NONE);

    public MeshState {
        if (blend == null || cull == null) throw new IllegalArgumentException("Missing raster policy");
        if (depthWrite && !depthTest) throw new IllegalArgumentException("Depth writes require depth testing");
    }

    void apply(GL20 gl) {
        enable(gl, GL_DEPTH_TEST, depthTest);
        if (depthTest) gl.glDepthFunc(GL_LEQUAL);
        gl.glDepthMask(depthWrite);
        enable(gl, GL_CULL_FACE, cull != Cull.NONE);
        if (cull != Cull.NONE) {
            gl.glFrontFace(GL_CCW);
            gl.glCullFace(cull == Cull.BACK ? GL_BACK : GL_FRONT);
        }
        enable(gl, GL_BLEND, blend != Blend.OPAQUE);
        if (blend != Blend.OPAQUE) {
            gl.glBlendEquation(GL_FUNC_ADD);
            int src = blend == Blend.PREMULTIPLIED ? GL_ONE : GL_SRC_ALPHA;
            int dst = blend == Blend.ADDITIVE ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA;
            gl.glBlendFuncSeparate(src, dst, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    static void enable(GL20 gl, int flag, boolean enabled) {
        if (enabled) gl.glEnable(flag);
        else gl.glDisable(flag);
    }
}
