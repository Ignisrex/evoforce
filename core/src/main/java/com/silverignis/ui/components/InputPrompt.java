package com.silverignis.ui.components;

import com.badlogic.gdx.scenes.scene2d.ui.Label;

/** A keycap label anchored by its lower right corner in card coordinates. */
public final class InputPrompt extends Label {
    private final float right;
    private final float bottom;

    public InputPrompt(LabelStyle style, float right, float bottom) {
        super("", style);
        this.right = right;
        this.bottom = bottom;
        setVisible(false);
    }

    public void showKey(String text) {
        setVisible(text != null);
        if (text == null || text.contentEquals(getText())) return;
        setText(text);
        pack();
        setPosition(right - getWidth(), bottom);
    }
}
