package com.silverignis.ui.settings;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.silverignis.settings.SettingsSession;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.silverignis.ui.settings.SettingsStyle.*;

final class SettingsSlider extends Actor implements SettingsTab.Row {
    private static final int START = 480, END = 1110;
    private final SettingsStyle style;
    private final String label, description;
    private final Supplier<Float> read;
    private final Consumer<Float> write;
    private final Runnable preview;
    private boolean focused;

    SettingsSlider(SettingsStyle style, String label, String description,
                   Supplier<Float> read, Consumer<Float> write, Runnable preview) {
        this.style = style;
        this.label = label;
        this.description = description;
        this.read = read;
        this.write = write;
        this.preview = preview;
        addListener(new InputListener() {
            @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (button != 0 || x < START - 80 || x > END + 80) return false;
                if (x < START - 20) adjust(-1);
                else if (x > END + 20) adjust(1);
                else {
                    drag(x);
                    return true;
                }
                return false;
            }

            @Override public void touchDragged(InputEvent event, float x, float y, int pointer) {
                drag(x);
            }
        });
    }

    private void drag(float x) {
        change(Math.round((x - START) * 100 / (END - START)));
    }

    private void change(int percent) {
        float next = Math.clamp(percent, 0, 100) / 100f;
        if (next == read.get()) return;
        write.accept(next);
        preview.run();
    }

    @Override public void adjust(int steps) { change(Math.round(read.get() * 100) + steps * 5); }
    @Override public void bind(SettingsSession session) { session.track(read, write); }
    @Override public Actor actor() { return this; }
    @Override public String description() { return description; }
    @Override public void focus(boolean selected) { focused = selected; }
    @Override public void reset() { write.accept(1f); }

    @Override public void draw(Batch batch, float alpha) {
        float x = getX(), y = getY() + getHeight()/2;
        float value = read.get();
        float fill = value * (END - START);
        if (focused) {
            style.box(batch, SELECT, x, y - 40, getWidth(), 80);
            style.box(batch, TEAL, x, y - 40, 4, 80);
            style.diamond(batch, GOLD, x + 30, y, 6);
        }
        style.text(batch, style.body, focused ? GOLD : TEXT, label, x + 58, y, 0);
        style.text(batch, style.body, MUTED, "<", x + START - 70, y, 40);
        style.text(batch, style.body, MUTED, ">", x + END + 30, y, 40);
        style.box(batch, LINE, x + START, y - 4, END - START, 8);
        style.box(batch, TEAL, x + START, y - 4, fill, 8);
        style.diamond(batch, INK, x + START + fill, y, 13);
        style.diamond(batch, focused ? GOLD : TEAL, x + START + fill, y, 10);
        style.text(batch, style.small, TEXT, Math.round(value * 100) + "%", x + END + 90, y, 100);
    }
}
