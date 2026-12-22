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
    private final Icon icon;
    private float brightness;
    boolean focused;
    private final String label, description;
    private final T defaultValue;

    SettingsRow(SettingsStyle style, SettingsStyle.Icon icon, String label, String description, T defaultValue,
                Supplier<T> read, Consumer<T> write) {
        this.style = style;
        this.icon = icon;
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

    @Override public void act(float delta) {
        super.act(delta);
        brightness = Math.clamp(brightness + (focused ? 1 : -1) * delta * 10, 0f, 1f);
    }

    @Override public void draw(Batch batch, float alpha) {
        float x = getX(), y = getY() + getHeight()/2;
        if (brightness > 0) style.highlight(batch, x, y, getWidth(), ROW_HEIGHT, brightness);
        if (focused) style.icon(batch, Icon.FOCUS, ACCENT, x + 26, y, 33);
        style.icon(batch, icon, focused ? ACCENT : TEXT, x + 72, y, 41);
        style.text(batch, style.body, TEXT, label, x + 110, y, 0);
        style.icon(batch, Icon.LEFT, TEXT, x + START - 50, y, 34);
        style.icon(batch, Icon.RIGHT, TEXT, x + END + 50, y, 34);
        drawValue(batch, x, y);
    }

    abstract void drawValue(Batch batch, float x, float y);
}
