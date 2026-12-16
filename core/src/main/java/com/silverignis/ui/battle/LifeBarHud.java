package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.silverignis.entities.Player;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

public final class LifeBarHud extends VitalsMeter {
    public static final float MARGIN_LEFT = 0.4f;
    public static final float MARGIN_TOP = 0.3f;
    public static final float BAR_WIDTH = WIDTH;
    private static final float TRACK = 0.24f;
    public static final float BAR_HEIGHT = TRACK + HEADER;
    private static final Color HIGH = UiTheme.rgb(0x46, 0xdc, 0x85);
    private final HealthTrail trail = new HealthTrail();
    private final Bezel loss;
    private final Color tint = new Color();
    private int hp = -1;
    private int max;
    private float pulse;
    private boolean healed;

    LifeBarHud(RoundedRectShader shader, Label.LabelStyle style) {
        super(shader, style, TRACK);
        loss = new Bezel(shader).fill(UiTheme.WARNING).radius(TRACK / 4);
        addActorBefore(fill, loss);
    }

    void refresh(Player player) {
        int next = player.getHp();
        int capacity = Math.max(1, player.getMaxHp());
        if (next == hp && capacity == max) return;
        float ratio = next / (float) capacity;
        if (hp < 0 || max != capacity) {
            trail.reset(ratio);
            pulse = 0;
        } else {
            healed = next > hp;
            if (healed) trail.reset(ratio);
            else trail.damage(ratio);
            pulse = 1;
        }
        hp = next;
        max = capacity;
        value.setText("HP  " + hp + " / " + max);
        hint.setText(ratio <= 0.25f ? "CRITICAL" : "");
        hint.setColor(UiTheme.CRITICAL);
        level(ratio, tint);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (hp < 0) return;
        float ratio = hp / (float) max;
        trail.advance(delta);
        loss.setVisible(trail.ratio() > ratio);
        loss.setBounds(0, 0, WIDTH * trail.ratio(), TRACK);
        boolean critical = ratio <= 0.25f;
        Color base = critical ? UiTheme.CRITICAL : ratio <= 0.5f ? UiTheme.GOLD : HIGH;
        Color accent = healed ? UiTheme.RECOVERY : UiTheme.CRITICAL;
        tint.set(base).lerp(healed || critical ? Color.WHITE : UiTheme.CRITICAL, pulse * 0.72f);
        frame.border(pulse > 0 ? accent : critical ? UiTheme.CRITICAL : UiTheme.OUTLINE_60,
            pulse > 0 ? UiTheme.BORDER : UiTheme.BORDER_THIN);
        pulse = Math.max(0f, pulse - delta / (healed ? 0.25f : 0.12f));
    }
}
