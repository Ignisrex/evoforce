package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

/** Two stable text anchors over a shared meter track. All measurements are world units. */
abstract class VitalsMeter extends Group {
    static final float WIDTH = 4f;
    static final float HEADER = 0.27f;
    final Label value;
    final Label hint;
    final Bezel fill;
    final Bezel frame;
    private final float height;

    VitalsMeter(RoundedRectShader shader, Label.LabelStyle style, float height) {
        this.height = height;
        value = new Label("", style);
        hint = new Label("", style);
        hint.setAlignment(Align.right);
        for (Label text : new Label[]{value, hint}) {
            text.setBounds(0, height, WIDTH, HEADER);
            addActor(text);
        }
        Bezel track = new Bezel(shader).fill(UiTheme.SURF_LOW).radius(height / 4);
        track.setBounds(0, 0, WIDTH, height);
        addActor(track);
        fill = new Bezel(shader).radius(height / 4);
        addActor(fill);
        frame = new Bezel(shader).radius(height / 4).border(UiTheme.OUTLINE_60, UiTheme.BORDER_THIN);
        frame.setBounds(0, 0, WIDTH, height);
        addActor(frame);
    }

    void level(float ratio, Color color) {
        fill.fill(color);
        fill.setVisible(ratio > 0);
        fill.setBounds(0, 0, WIDTH * Math.clamp(ratio, 0f, 1f), height);
    }
}
