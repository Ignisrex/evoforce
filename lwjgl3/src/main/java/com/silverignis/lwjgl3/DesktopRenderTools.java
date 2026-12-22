package com.silverignis.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.silverignis.render.MsaaMode;
import com.silverignis.render.RenderTools;

import java.util.EnumSet;

final class DesktopRenderTools implements RenderTools {
    private final PerformanceOverlay overlay = new PerformanceOverlay();
    private MsaaMode mode = MsaaMode.parse(System.getProperty("evoforce.msaa"));
    private EnumSet<MsaaMode> supported;
    private MultisampleTarget target;
    private boolean sceneDrawn;

    private void detectModes() {
        // The launcher constructs us before the desktop GL context exists.
        if (supported != null) return;
        supported = MultisampleTarget.supportedModes();
        mode = mode.bestAvailable(supported);
    }

    @Override public EnumSet<MsaaMode> supportedModes() {
        detectModes();
        return supported.clone();
    }

    @Override public MsaaMode msaa() {
        detectModes();
        return mode;
    }

    @Override public void setMsaa(MsaaMode requested) {
        detectModes();
        MsaaMode next = requested.bestAvailable(supported);
        if (next == mode) return;
        release();
        mode = next;
        Gdx.app.log("Graphics", "Scene MSAA " + mode.label);
    }

    @Override
    public void beginFrame() {
        sceneDrawn = false;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) {
            setMsaa(msaa().next(supported));
        }
        overlay.begin();
    }

    @Override
    public void beginScene(int width, int height) {
        detectModes();
        sceneDrawn = false;
        if (width <= 0 || height <= 0) return;
        if (target != null && !target.matches(width, height)) release();
        while (target == null && mode != MsaaMode.OFF) {
            target = MultisampleTarget.create(width, height, mode.samples);
            if (target == null) {
                supported.remove(mode);
                MsaaMode fallback = mode.bestAvailable(supported);
                Gdx.app.log("Graphics", mode.label + " MSAA unavailable, using " + fallback.label);
                mode = fallback;
            }
        }
        if (target != null) {
            target.bind();
            sceneDrawn = true;
        }
    }

    @Override
    public void resolveScene(int targetFramebuffer) {
        if (sceneDrawn) target.resolve(targetFramebuffer);
    }

    @Override
    public void endFrame() {
        overlay.end(sceneDrawn || mode == MsaaMode.OFF ? mode.label : mode.label + " requested");
    }

    private void release() {
        if (target != null) target.dispose();
        target = null;
    }

    @Override
    public void dispose() {
        release();
        overlay.dispose();
    }
}
