package com.silverignis.lwjgl3;

import com.badlogic.gdx.utils.Disposable;
import com.silverignis.render.MsaaMode;
import org.lwjgl.opengl.GL;

import java.util.EnumSet;

import static org.lwjgl.opengl.GL30.*;

/** Owns one color/depth pair. Only the resolved color is needed for the sprite pass. */
final class MultisampleTarget implements Disposable {
    private final int width, height;
    private final int framebuffer, color, depth;

    static EnumSet<MsaaMode> supportedModes() {
        int max = GL.getCapabilities().OpenGL30 ? glGetInteger(GL_MAX_SAMPLES) : 0;
        var modes = EnumSet.allOf(MsaaMode.class);
        modes.removeIf(mode -> mode.samples > max);
        return modes;
    }

    static MultisampleTarget create(int width, int height, int samples) {
        if (Math.max(width, height) > glGetInteger(GL_MAX_RENDERBUFFER_SIZE)) return null;
        int previous = glGetInteger(GL_FRAMEBUFFER_BINDING);
        int previousBuffer = glGetInteger(GL_RENDERBUFFER_BINDING);
        try {
            var target = new MultisampleTarget(width, height, samples);
            // A driver may round up the requested count. Only advertise exact matches.
            if (glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE
                && glGetInteger(GL_SAMPLES) == samples) return target;
            target.dispose();
            return null;
        } finally {
            glBindRenderbuffer(GL_RENDERBUFFER, previousBuffer);
            glBindFramebuffer(GL_FRAMEBUFFER, previous);
        }
    }

    private MultisampleTarget(int width, int height, int samples) {
        this.width = width;
        this.height = height;
        framebuffer = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
        color = attach(GL_RGBA8, GL_COLOR_ATTACHMENT0, samples);
        depth = attach(GL_DEPTH_COMPONENT16, GL_DEPTH_ATTACHMENT, samples);
    }

    private int attach(int format, int attachment, int samples) {
        int buffer = glGenRenderbuffers();
        glBindRenderbuffer(GL_RENDERBUFFER, buffer);
        glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, format, width, height);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, attachment, GL_RENDERBUFFER, buffer);
        return buffer;
    }

    boolean matches(int width, int height) {
        return this.width == width && this.height == height;
    }

    void bind() {
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
        glEnable(GL_MULTISAMPLE);
    }

    void resolve(int targetFramebuffer) {
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, targetFramebuffer);
        glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL_COLOR_BUFFER_BIT, GL_NEAREST);
        glBindFramebuffer(GL_FRAMEBUFFER, targetFramebuffer);
    }

    @Override
    public void dispose() {
        glDeleteFramebuffers(framebuffer);
        glDeleteRenderbuffers(color);
        glDeleteRenderbuffers(depth);
    }
}
