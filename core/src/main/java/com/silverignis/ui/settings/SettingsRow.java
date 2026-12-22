package com.silverignis.ui.settings;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.silverignis.settings.SettingsSession;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.silverignis.ui.settings.SettingsStyle.*;

abstract class SettingsRow<T> extends Actor implements SettingsTab.Row {
    static final int START = 480, END = 1110;
    final SettingsStyle style;
    final Supplier<T> read;
    final Consumer<T> write;
    boolean focused;
    private final String label, description;
    private final T defaultValue;

    SettingsRow(SettingsStyle style, String label, String description, T defaultValue,
                Supplier<T> read, Consumer<T> write) {
        this.style = style;
        this.label = label;
        this.description = description;
        this.defaultValue = defaultValue;
        this.read = read;
        this.write = write;
    }

    @Override public void bind(SettingsSession session) { session.track(read, write); }
    @Override public Actor actor() { return this; }
    @Override public String description() { return description; }
    @Override public void focus(boolean selected) { focused = selected; }
    @Override public void reset() { write.accept(defaultValue); }

    @Override public void draw(Batch batch, float alpha) {
        float x = getX(), y = getY() + getHeight()/2;
        if (focused) {
            style.box(batch, SELECT, x, y - 40, getWidth(), 80);
            style.box(batch, TEAL, x, y - 40, 4, 80);
            style.diamond(batch, GOLD, x + 30, y, 6);
        }
        style.text(batch, style.body, focused ? GOLD : TEXT, label, x + 58, y, 0);
        style.text(batch, style.body, MUTED, "<", x + START - 70, y, 40);
        style.text(batch, style.body, MUTED, ">", x + END + 30, y, 40);
        drawValue(batch, x, y);
    }

    abstract void drawValue(Batch batch, float x, float y);
}
