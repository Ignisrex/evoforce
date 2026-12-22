package com.silverignis.render;

import com.badlogic.gdx.utils.Disposable;

import java.util.Set;

/** Optional backend hooks. The default draws directly into the bound framebuffer. */
public interface RenderTools extends Disposable {
    default Set<MsaaMode> supportedModes() { return Set.of(MsaaMode.OFF); }
    default MsaaMode msaa() { return MsaaMode.OFF; }
    default void setMsaa(MsaaMode mode) {}
    default void beginFrame() {}
    default void beginScene(int width, int height) {}
    default void resolveScene(int targetFramebuffer) {}
    default void endFrame() {}
    @Override default void dispose() {}
}
