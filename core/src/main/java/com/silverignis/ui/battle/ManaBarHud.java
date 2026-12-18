package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.silverignis.components.ManaPool;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

public final class ManaBarHud extends VitalsMeter {
    private static final float TRACK = 0.16f;
    static final float BAR_HEIGHT = TRACK + HEADER;
    private final Bezel gate;
    private final Color glow = new Color();
    private State previous;
    private int amount = -1;
    private int max;
    private String lastKey;
    private float pulse;

    enum State { CHARGING, READY, FULL, DEBT, BURST, TUCKED }

    static State state(ManaPool mana, boolean pending, boolean tucked) {
        if (tucked) return State.TUCKED;
        if (mana.getDebt() > 0) return State.DEBT;
        if (!mana.canOpenMenu()) return State.CHARGING;
        if (pending) return State.BURST;
        return mana.getCurrent() >= mana.getMax() ? State.FULL : State.READY;
    }

    ManaBarHud(RoundedRectShader shader, Label.LabelStyle style) {
        super(shader, style, TRACK);
        gate = new Bezel(shader);
        gate.setBounds((WIDTH - 0.035f) / 2f, -0.015f, 0.035f, TRACK + 0.03f);
        addActor(gate);
    }

    void refresh(ManaPool mana, boolean pending, boolean tucked, String key) {
        State current = state(mana, pending, tucked);
        boolean debt = current == State.DEBT;
        boolean ready = current == State.READY || current == State.FULL;
        int capacity = Math.max(1, mana.getMax());
        float units = debt ? mana.getDebt() : mana.getCurrent();
        // Never claim a whole MP before it is spendable, or zero debt before it clears.
        int displayed = debt ? (int) Math.ceil(units * 10) : (int) units;
        level(units / capacity, debt ? UiTheme.DEBT : current == State.FULL ? UiTheme.CYAN : UiTheme.MANA);
        if (previous != current || !key.equals(lastKey)) {
            if (previous != current) pulse = ready ? 1f : 0f;
            gate.setVisible(!debt);
            gate.fill(ready ? UiTheme.TEXT : UiTheme.OUTLINE);
            hint.setColor(debt ? UiTheme.DEBT : ready ? UiTheme.CYAN_HI : UiTheme.TEXT_DIM);
            hint.setText(switch (current) {
                case CHARGING -> "CHARGING";
                case READY, FULL -> "[" + key + "] SELECT READY";
                case DEBT -> "REPAYING";
                case BURST -> "BURST ACTIVE";
                case TUCKED -> "FIELD VIEW";
            });
            frame.border(ready ? UiTheme.CYAN : debt ? UiTheme.DEBT : UiTheme.OUTLINE_60, UiTheme.BORDER_THIN);
            lastKey = key;
        }
        if (displayed != amount || capacity != max || previous != current) {
            value.setColor(debt ? UiTheme.DEBT : UiTheme.TEXT);
            value.setText(debt ? "DEBT  " + displayed / 10 + "." + displayed % 10
                : "MP  " + displayed + "/" + capacity + (current == State.FULL ? " FULL" : ""));
            amount = displayed;
            max = capacity;
        }
        previous = current;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        pulse = Math.max(0, pulse - delta / 0.42f);
        glow.set(UiTheme.CYAN);
        glow.a = pulse * 0.75f;
        frame.glow(pulse > 0 ? glow : null, UiTheme.GLOW_WIDTH);
    }
}
