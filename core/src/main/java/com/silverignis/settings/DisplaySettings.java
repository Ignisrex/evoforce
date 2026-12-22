package com.silverignis.settings;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Preferences;
import com.silverignis.render.MsaaMode;
import com.silverignis.render.RenderTools;

import java.util.List;

/** Keep display edits pending until Apply, even while audio is previewing live. */
public final class DisplaySettings {
    public static final String PREFERENCES = "evoforce-display";

    private final Graphics graphics;
    private final RenderTools renderer;
    private final Preferences preferences;
    private int windowWidth, windowHeight;
    private boolean fullscreen;
    private boolean switching;
    private MsaaMode msaa;
    private MsaaMode initialMsaa;

    public DisplaySettings(Graphics graphics, RenderTools renderer, Preferences preferences) {
        this.graphics = graphics;
        this.renderer = renderer;
        this.preferences = preferences;
        windowWidth = graphics.getWidth();
        windowHeight = graphics.getHeight();
    }

    public void load() {
        if (System.getProperty("evoforce.msaa") == null) {
            renderer.setMsaa(MsaaMode.parse(preferences.getString("msaa", "4x")));
        }
        if (preferences.getBoolean("fullscreen", false)) switchWindow(true);
        beginEdit();
    }

    public void beginEdit() {
        fullscreen = graphics.isFullscreen();
        initialMsaa = msaa = renderer.msaa();
    }

    public List<MsaaMode> modes() { return renderer.supportedModes().stream().sorted().toList(); }
    public boolean switching() { return switching; }
    public boolean fullscreen() { return fullscreen; }
    public void setFullscreen(boolean value) { fullscreen = value; }
    public MsaaMode msaa() { return msaa; }
    public void setMsaa(MsaaMode value) { msaa = value; }

    public boolean apply() {
        if (!switchWindow(fullscreen)) return false;
        preferences.putBoolean("fullscreen", graphics.isFullscreen());
        // An audio-only save must not persist temporary F4 or JVM overrides.
        if (msaa != initialMsaa) {
            renderer.setMsaa(msaa);
            initialMsaa = msaa = renderer.msaa();
            preferences.putString("msaa", msaa.label);
        }
        preferences.flush();
        return true;
    }

    private boolean switchWindow(boolean requested) {
        if (requested == graphics.isFullscreen()) return true;
        if (!graphics.supportsDisplayModeChange()) return false;
        switching = true;
        try {
            if (requested) {
                windowWidth = graphics.getWidth();
                windowHeight = graphics.getHeight();
                graphics.setFullscreenMode(graphics.getDisplayMode(graphics.getMonitor()));
            } else {
                graphics.setWindowedMode(windowWidth, windowHeight);
            }
            return graphics.isFullscreen() == requested;
        } finally {
            switching = false;
        }
    }
}
