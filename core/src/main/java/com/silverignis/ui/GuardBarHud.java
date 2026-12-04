package com.silverignis.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.silverignis.components.ActionController;

public class GuardBarHud extends Group {

    public static final float BAR_WIDTH = LifeBarHud.BAR_WIDTH * 0.6f;
    public static final float BAR_HEIGHT = ManaBarHud.BAR_HEIGHT * 0.5f;
    public static final float GAP_BELOW_MANA = 0.06f;

    private static final Color READY = new Color(0.62f, 0.84f, 1f, 1f);
    private static final Color LOCKED = UiTheme.withA(READY, 0.35f);

    private final Bezel fill;

    public GuardBarHud(RoundedRectShader shader) {
        float radius = BAR_HEIGHT * 0.5f;

        Bezel bg = new Bezel(shader).fill(UiTheme.SURF_LOW).radius(radius);
        bg.setBounds(0f, 0f, BAR_WIDTH, BAR_HEIGHT);
        addActor(bg);

        fill = new Bezel(shader).radius(radius);
        addActor(fill);

        Bezel frame = new Bezel(shader).border(UiTheme.OUTLINE_80, UiTheme.BORDER_THIN).radius(radius);
        frame.setBounds(0f, 0f, BAR_WIDTH, BAR_HEIGHT);
        addActor(frame);
    }

    public void refresh(ActionController guard) {
        fill.fill(guard.guardLocked() ? LOCKED : READY);
        fill.setBounds(0f, 0f, BAR_WIDTH * guard.guardRatio(), BAR_HEIGHT);
    }
}
