package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.silverignis.systems.combat.Status;
import com.silverignis.ui.theme.UiTheme;
import com.silverignis.ui.components.StatusReadout;

/**
 * One status-effect readout in the {@link StatusHud} tray: icon with the
 * remaining-time text underneath. The text is tinted by the status's
 * polarity — {@link UiTheme#RECOVERY} green for buffs, {@link UiTheme#CRITICAL}
 * red for debuffs.
 */
public class StatusIndicator extends Group {

    static final float WIDTH     = 0.55f;
    static final float ICON_SIZE = 0.3f;
    static final float TEXT_H    = 0.20f;
    static final float HEIGHT    = TEXT_H + ICON_SIZE;

    private final Label timer;
    private int previous = Integer.MIN_VALUE;

    StatusIndicator(Texture icon, Label.LabelStyle style, boolean beneficial) {
        setSize(WIDTH, HEIGHT);
        Image image = new Image(icon);
        image.setBounds((WIDTH - ICON_SIZE) / 2f, TEXT_H, ICON_SIZE, ICON_SIZE);
        addActor(image);

        timer = new Label("", style);
        timer.setColor(beneficial ? UiTheme.RECOVERY : UiTheme.CRITICAL);
        addActor(timer);
    }

    void update(Status s) {
        boolean persistent = s.lifetime() == Status.Lifetime.PERSISTENT;
        timer.setVisible(!persistent);
        if (persistent) return;
        int stacks = s.stacks();
        int ticks = StatusReadout.tenths(s.getRemaining());
        int reading = stacks > 0 ? -stacks : ticks;
        if (reading == previous) return;
        previous = reading;
        if (s.lifetime() == Status.Lifetime.TURNS) timer.setText(stacks + "T");
        else timer.setText(stacks > 0 ? "x" + stacks : StatusReadout.time(s.getRemaining()));
        timer.pack();
        timer.setPosition((WIDTH - timer.getWidth()) / 2f, 0f);
    }
}
