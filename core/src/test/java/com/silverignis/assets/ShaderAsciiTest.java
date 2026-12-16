package com.silverignis.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ShaderAsciiTest {
    /** Strict GLSL compilers reject any non-ASCII byte, comments included. */
    @Test
    void shaderSourcesAreAscii() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("../assets"))) {
            List<Path> bad = files
                    .filter(p -> p.toString().matches(".*\\.(frag|vert|glsl)"))
                    .filter(ShaderAsciiTest::hasNonAscii)
                    .toList();
            assertEquals(List.of(), bad);
        }
    }

    private static boolean hasNonAscii(Path p) {
        try {
            for (byte b : Files.readAllBytes(p)) {
                if (b < 0) return true;
            }
            return false;
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
