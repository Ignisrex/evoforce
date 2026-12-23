package com.silverignis.environment;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class CaveShaderTest {
    @Test void expandedCaveShadersAreAsciiIncludingDependencyComments() {
        var previous = Gdx.files;
        try {
            Gdx.files = new HeadlessFiles();
            String prism = CaveCrystals.fragmentSource(Gdx.files.local("../assets/models/shaders"));
            assertFalse(prism.contains("#include"));
            assertTrue(prism.contains("celBands("));
            assertTrue(StandardCharsets.US_ASCII.newEncoder().canEncode(prism));
            for (var material : CaveMaterial.values()) {
                var config = material.shaderConfig();
                assertTrue(config.fragmentShader.contains("vec3 applyVolumeAttenuation("), "Expected expanded lights.glsl");
                assertTrue(StandardCharsets.US_ASCII.newEncoder().canEncode(config.fragmentShader), material.name());
                assertTrue(StandardCharsets.US_ASCII.newEncoder().canEncode(config.vertexShader), material.name());
            }
        } finally {
            Gdx.files = previous;
        }
    }
}
