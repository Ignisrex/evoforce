package com.silverignis.ui.settings;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

final class SettingsChoice<T> extends SettingsRow<T> {
    private final List<T> values;
    private final Function<T, String> format;

    SettingsChoice(SettingsStyle style, SettingsStyle.Icon icon, String label, String description, List<T> values, T defaultValue,
                   Function<T, String> format, Supplier<T> read, Consumer<T> write) {
        super(style, icon, label, description, defaultValue, read, write);
        this.values = List.copyOf(values);
        this.format = format;
        addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (x >= START - 80 && x <= END + 80) adjust(x < START ? -1 : 1);
            }
        });
    }

    @Override public void adjust(int steps) {
        int index = Math.floorMod(values.indexOf(read.get()) + steps, values.size());
        write.accept(values.get(index));
    }

    @Override void drawValue(Batch batch, float x, float y) {
        style.text(batch, style.body, SettingsStyle.TEAL, format.apply(read.get()), x + START, y, END - START);
    }
}
