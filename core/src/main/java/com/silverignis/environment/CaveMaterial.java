package com.silverignis.environment;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;
import net.mgsx.gltf.scene3d.shaders.PBRShaderProvider;

/** Profiles extend gdx-gltf's lit result before gamma correction. */
enum CaveMaterial {
    SLATE("slate", "shadeSlate(color, baseColor.rgb, v_position, n)", null),
    FLORA("flora", "shadeFlora(color, baseColor.rgb, n, v_bladeUV)", null),
    EMBER_CAP("ember_cap", "shadeEmberCap(color, baseColor.rgb, n, v)",
        new InkOutline.Style(Color.valueOf("351735"), .014f));

    private final String file;
    private final String expression;
    final InkOutline.Style ink;

    CaveMaterial(String file, String expression, InkOutline.Style ink) {
        this.file = file;
        this.expression = expression;
        this.ink = ink;
    }

    ModelBatch createBatch() {
        return new ModelBatch(PBRShaderProvider.createDefault(shaderConfig()));
    }

    PBRShaderConfig shaderConfig() {
        var config = PBRShaderProvider.createDefaultConfig();
        config.numDirectionalLights = 3;
        config.numPointLights = 3;
        config.numSpotLights = 0;
        if (this == FLORA) config.vertexShader = bladeVertexShader();
        String source = config.fragmentShader;
        String hook = "vec3 color = ambientColor + f_diffuse + f_specular;";
        int main = source.lastIndexOf("void main()");
        if (main < 0 || source.indexOf(hook, main) < 0) {
            throw new IllegalStateException("Check the " + file + " shader hook after changing gdx-gltf");
        }
        config.fragmentShader = source.substring(0, main) + ComicShader.functions(this == FLORA) + ComicShader.read(file)
            + source.substring(main).replace(hook, hook + "\n    color = " + expression + ";");
        // gdx-gltf 2.2.1 includes U+221E in a lights.glsl comment. Strict drivers
        // can reject non-ASCII bytes even in comments. Preserve compiler line numbers.
        config.vertexShader = ascii(config.vertexShader);
        config.fragmentShader = ascii(config.fragmentShader);
        return config;
    }

    private static String ascii(String source) {
        return source.replaceAll("[^\\p{ASCII}]", " ");
    }

    // gdx-gltf normally forwards UVs only for textured materials. Leaves and
    // petals use their raw UVs as blade coordinates even with vertex tint alone.
    private static String bladeVertexShader() {
        String source = PBRShaderProvider.getDefaultVertexShader();
        String hook = "void main() {";
        if (!source.contains(hook)) throw new IllegalStateException("Check the flora vertex shader hook");
        return source.replace(hook, """
            #ifndef textureFlag
            attribute vec2 a_texCoord0;
            #endif
            varying vec2 v_bladeUV;
            void main() {
                v_bladeUV = a_texCoord0;
            """);
    }
}
