package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.silverignis.components.ActionController;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

final class GuardBarHud extends Group {
    static final float BAR_HEIGHT = 0.26f;
    private static final float WIDTH = 2.62f;
    private static final float TRACK = 0.105f;
    private static final float Y = (BAR_HEIGHT - TRACK) / 2;
    private static final Color READY = UiTheme.rgb(0x9e, 0xd6, 0xff);
    private final Bezel fill;
    private final Label caption;
    private int breaks;
    private float remaining;
    private String feedback;
    private Color accent;

    GuardBarHud(RoundedRectShader shader, Label.LabelStyle style, Texture pixel) {
        caption = new Label("GUARD", style);
        caption.setBounds(0, 0, VitalsMeter.WIDTH - WIDTH, BAR_HEIGHT);
        addActor(caption);
        float x = VitalsMeter.WIDTH - WIDTH;
        Bezel track = new Bezel(shader).fill(UiTheme.OUTLINE_V).radius(0.025f);
        track.setBounds(x, Y, WIDTH, TRACK);
        addActor(track);
        fill = new Bezel(shader).radius(0.025f);
        addActor(fill);
        for (int i = 1; i < 8; i++) {
            Image gap = new Image(pixel);
            gap.setColor(UiTheme.PANEL);
            gap.setBounds(x + i * WIDTH / 8 - 0.012f, Y, 0.024f, TRACK);
            addActor(gap);
        }
    }

    void blocked() { flash("BLOCK", Color.WHITE, 0.22f); }
    void parried() { flash("PARRY", UiTheme.GOLD, 0.38f); }

    private void flash(String text, Color color, float duration) {
        feedback = text;
        accent = color;
        remaining = duration;
    }

    void refresh(ActionController guard) {
        if (breaks != guard.guardBreaks()) {
            breaks = guard.guardBreaks();
            flash("BREAK", UiTheme.CRITICAL, 0.42f);
        }
        float ratio = guard.guardRatio();
        boolean low = ratio <= 0.25f;
        String state = guard.guardLocked() ? "LOCKED" : guard.isGuarding() ? "GUARDING"
            : low ? "LOW GUARD" : "GUARD";
        Color color = guard.guardLocked() ? UiTheme.OUTLINE : low ? UiTheme.WARNING
            : guard.isGuarding() ? UiTheme.CYAN_HI : READY;
        caption.setText(remaining > 0 ? feedback : state);
        caption.setColor(remaining > 0 ? accent : color);
        fill.fill(remaining > 0 ? accent : color);
        fill.setVisible(ratio > 0);
        fill.setBounds(VitalsMeter.WIDTH - WIDTH, Y, WIDTH * ratio, TRACK);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        remaining = Math.max(0f, remaining - delta);
    }
}
