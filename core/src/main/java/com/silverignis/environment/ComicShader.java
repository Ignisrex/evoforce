package com.silverignis.environment;

import com.badlogic.gdx.Gdx;

/** Shared GLSL for both the lit cave materials and vertex-colored panel pass. */
final class ComicShader {
    private ComicShader() {}

    static String functions(boolean foliage) {
        return read("cel") + (foliage ? read("foliage") : "");
    }

    static String read(String name) {
        return Gdx.files.internal("models/shaders/" + name + ".glsl").readString("UTF-8") + "\n";
    }
}
