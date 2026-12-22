package com.silverignis.particles;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParticleClipTest {
    @Test void frameStaysInSelectedVariantThroughLifetimeBoundary() {
        TextureRegion[][] clips = {
            {new TextureRegion()},
            {new TextureRegion(), new TextureRegion()}
        };
        var spec = new EmitterSpec.Builder().animations(clips).build();
        assertSame(clips[0][0], spec.frame(0, .9f));
        assertSame(clips[1][0], spec.frame(1, 0));
        assertSame(clips[1][0], spec.frame(1, Math.nextDown(.5f)));
        assertSame(clips[1][1], spec.frame(1, .5f));
        assertSame(clips[1][1], spec.frame(1, 1));
    }

    @Test void rejectsMissingFrames() {
        var builder = new EmitterSpec.Builder();
        assertThrows(IllegalArgumentException.class, () -> builder.animations(new TextureRegion[0][]));
        assertThrows(IllegalArgumentException.class, () -> builder.animations(new TextureRegion[1][0]));
    }
}
