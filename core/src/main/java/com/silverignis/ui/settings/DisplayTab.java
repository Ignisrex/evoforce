package com.silverignis.ui.settings;

import com.silverignis.render.MsaaMode;
import com.silverignis.settings.DisplaySettings;

import java.util.List;
import java.util.Set;

public final class DisplayTab {
    public static SettingsTab create(SettingsStyle style, DisplaySettings display) {
        List<MsaaMode> modes = display.modes();
        return new SettingsTab("Display", SettingsStyle.Icon.MONITOR, "VIDEO", List.of(
            new SettingsChoice<>(style, SettingsStyle.Icon.MONITOR, "Window Mode",
                "Apply to switch modes. Fullscreen uses the current monitor resolution.",
                List.of(false, true), false, value -> value ? "Fullscreen" : "Windowed",
                display::fullscreen, display::setFullscreen),
            new SettingsChoice<>(style, SettingsStyle.Icon.AA, "Anti-Aliasing",
                modes.size() == 1 ? "This device does not support scene MSAA."
                    : "MSAA smooths 3D battle edges. Higher levels use more GPU time and memory.",
                modes, MsaaMode.X4.bestAvailable(Set.copyOf(modes)),
                mode -> mode == MsaaMode.OFF ? "Off" : mode.samples + "x MSAA",
                display::msaa, display::setMsaa)
        ));
    }
}
