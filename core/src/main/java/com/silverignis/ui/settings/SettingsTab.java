package com.silverignis.ui.settings;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.silverignis.settings.SettingsSession;

import java.util.List;

public record SettingsTab(String title, SettingsStyle.Icon icon, String section, List<Row> rows) {
    public interface Row {
        String description();
        Actor actor();
        void focus(boolean selected);
        void adjust(int steps);
        default boolean repeats() { return false; }
        void reset();
        void bind(SettingsSession session);
    }
}
