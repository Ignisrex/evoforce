package com.silverignis.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;

/** Premultiplied ribbon material with normalized time and a borrowed texture on unit zero. */
final class RibbonMaterial implements Disposable {
    private final ShaderProgram program;
    private final Texture texture;

    RibbonMaterial(String fragment, Texture texture) {
        this.texture = texture;
        program = new ShaderProgram(Gdx.files.internal("skills/shaders/ribbon.vert"),
            Gdx.files.internal(fragment));
        if (!program.isCompiled()) {
            String log = program.getLog();
            program.dispose();
            throw new IllegalStateException(fragment + ": " + log);
        }
        for (String attribute : new String[]{"a_position", "a_texCoord0", "a_lane"}) {
            if (!program.hasAttribute(attribute)) fail(fragment, attribute);
        }
        for (String uniform : new String[]{"u_projTrans", "u_placement", "u_time", "u_texture"}) {
            if (!program.hasUniform(uniform)) fail(fragment, uniform);
        }
    }

    private void fail(String fragment, String input) {
        program.dispose();
        throw new IllegalArgumentException(fragment + " requires active input " + input);
    }

    ShaderProgram bind(float time) {
        Gdx.gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
        texture.bind(0);
        program.bind();
        program.setUniformf("u_time", time);
        program.setUniformi("u_texture", 0);
        return program;
    }

    @Override public void dispose() { program.dispose(); }
}
