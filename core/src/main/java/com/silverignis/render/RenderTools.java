package com.silverignis.render;

import com.badlogic.gdx.utils.Disposable;

/** Optional backend hooks. The default draws directly into the bound framebuffer. */
public interface RenderTools extends Disposable {
    default void beginFrame() {}
    default void beginScene(int width, int height) {}
    default void resolveScene(int targetFramebuffer) {}
    default void endFrame() {}
    @Override default void dispose() {}
}
