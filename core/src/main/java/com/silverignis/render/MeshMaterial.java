package com.silverignis.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;

import static com.badlogic.gdx.graphics.GL20.*;

/** A borrowed program and its inputs. Active shader attributes define the required vertex layout. */
public record MeshMaterial(ShaderProgram shader, MeshState state, Bindings bindings) {
    /** Set material uniforms and optionally bind a 2D texture on unit zero. */
    @FunctionalInterface
    public interface Bindings {
        void bind(ShaderProgram program);
    }

    public MeshMaterial {
        if (!shader.isCompiled()) throw new IllegalArgumentException(shader.getLog());
        if (state == null || bindings == null) throw new IllegalArgumentException("Incomplete material");
        if (!shader.hasAttribute("a_position") || shader.getAttributeType("a_position") != GL_FLOAT_VEC3) {
            throw new IllegalArgumentException("Mesh shader requires vec3 a_position");
        }
        require(shader, "u_projView", GL_FLOAT_MAT4);
        require(shader, "u_world", GL_FLOAT_MAT4);
    }

    /** Texture and tint are borrowed. A mutable tint may be animated between draws. */
    public static MeshMaterial textured(ShaderProgram shader, MeshState state, Texture texture, Color tint) {
        return textured(shader, state, texture, tint, 0f);
    }

    /** A positive threshold discards holes before they can write depth. */
    public static MeshMaterial textured(ShaderProgram shader, MeshState state, Texture texture, Color tint,
                                        float alphaCutoff) {
        if (!(alphaCutoff >= 0f && alphaCutoff <= 1f)) throw new IllegalArgumentException("Invalid alpha cutoff");
        boolean supportsCutoff = shader.hasUniform("u_alphaCutoff");
        if (supportsCutoff || alphaCutoff > 0f) require(shader, "u_alphaCutoff", GL_FLOAT);
        require(shader, "u_texture", GL_SAMPLER_2D);
        require(shader, "u_tint", GL_FLOAT_VEC4);
        return new MeshMaterial(shader, state, program -> {
            if (supportsCutoff) program.setUniformf("u_alphaCutoff", alphaCutoff);
            texture.bind(0);
            program.setUniformi("u_texture", 0);
            program.setUniformf("u_tint", tint);
        });
    }

    private static void require(ShaderProgram shader, String name, int type) {
        if (!shader.hasUniform(name) || shader.getUniformType(name) != type) {
            throw new IllegalArgumentException("Missing or incompatible uniform " + name);
        }
    }

    void validate(VertexAttributes layout) {
        for (String name : shader.getAttributes()) {
            int count = switch (shader.getAttributeType(name)) {
                case GL_FLOAT -> 1;
                case GL_FLOAT_VEC2 -> 2;
                case GL_FLOAT_VEC3 -> 3;
                case GL_FLOAT_VEC4 -> 4;
                default -> throw new IllegalArgumentException("Unsupported attribute " + name);
            };
            int i = 0;
            while (i < layout.size() && !layout.get(i).alias.equals(name)) i++;
            if (i == layout.size() || layout.get(i).numComponents != count) {
                throw new IllegalArgumentException("Expected " + count + " components for " + name);
            }
        }
    }
}
