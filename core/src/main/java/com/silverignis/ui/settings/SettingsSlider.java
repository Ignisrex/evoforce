package com.silverignis.ui.settings;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.silverignis.ui.settings.SettingsStyle.*;

final class SettingsSlider extends SettingsRow<Float> {
    private final Runnable preview;

    SettingsSlider(SettingsStyle style, String label, String description,
                   Supplier<Float> read, Consumer<Float> write, Runnable preview) {
        super(style, label, description, 1f, read, write);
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

    @Override public boolean repeats() { return true; }
    @Override public void adjust(int steps) { change(Math.round(read.get() * 100) + steps * 5); }

    @Override void drawValue(Batch batch, float x, float y) {
        float value = read.get();
        float fill = value * (END - START);
        style.box(batch, LINE, x + START, y - 4, END - START, 8);
        style.box(batch, TEAL, x + START, y - 4, fill, 8);
        style.diamond(batch, INK, x + START + fill, y, 13);
        style.diamond(batch, focused ? GOLD : TEAL, x + START + fill, y, 10);
        style.text(batch, style.small, TEXT, Math.round(value * 100) + "%", x + END + 90, y, 100);
    }
}
