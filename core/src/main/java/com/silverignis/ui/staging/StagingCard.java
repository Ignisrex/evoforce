package com.silverignis.ui.staging;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.silverignis.skills.Skill;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.effects.EffectType;
import com.silverignis.skills.elements.Element;
import com.silverignis.systems.staging.StagingRules.Preview;

import java.util.Locale;

import static com.silverignis.ui.staging.HandLayout.*;
import static com.silverignis.ui.theme.UiTheme.*;

/** Staging card with a shared skill icon. The outer group lifts, the face shakes, and the art has its own bounds. */
public final class StagingCard extends Group {
    private final Skill skill;
    private final Group face = new Group();
    private float revealed = HEIGHT;
    private float reflowFrom, reflowTo, reflowAge;
    private static final float REFLOW = 0.145f;

    public StagingCard(Skill skill, Preview price, CardArtwork artwork,
                       Label.LabelStyle font, Label.LabelStyle numeral) {
        this.skill = skill;
        setSize(WIDTH, HEIGHT);
        face.setSize(WIDTH, HEIGHT);
        face.setOrigin(Align.center);
        addActor(face);
        float radius = price == null ? 0 : price.cost() >= 10 ? 0.69f : 0.54f;
        artwork.addTo(face, skill, price, radius);
        text(font, skill.getDisplayName().toUpperCase(Locale.ROOT), TEXT, 0.09f, 0.265f,
            WIDTH - 0.18f, Align.center);
        int damage = total(skill, EffectType.DAMAGE);
        int heal = total(skill, EffectType.HEAL);
        String value = damage > 0 ? damage + " DMG" : heal > 0 ? "+" + heal + " HP" : skill.getShape().name();
        Color stat = heal > 0 && damage == 0 ? RECOVERY : TEXT_DIM;
        if (price == null) {
            text(font, "CD " + (int) skill.getCooldown() + "T", TEXT_DIM, 0.08f, 0.01f, 0.66f, Align.left);
            text(font, value, stat, 0.77f, 0.01f, WIDTH - 0.85f, Align.right);
        } else {
            text(font, value, stat, 0.08f, 0.01f, WIDTH - 0.16f, Align.center);
            float center = radius * 0.4244f;
            text(numeral, Integer.toString(price.cost()), priceColor(price),
                0, HEIGHT - center - 0.19f, 2 * center, Align.center);
        }
    }

    void reveal(float height) { revealed = height; }

    @Override
    protected void drawChildren(Batch batch, float alpha) {
        if (revealed >= HEIGHT) {
            super.drawChildren(batch, alpha);
            return;
        }
        batch.flush();
        if (clipBegin(0, HEIGHT - revealed, WIDTH, revealed)) {
            super.drawChildren(batch, alpha);
            batch.flush();
            clipEnd();
        }
    }

    void settle() { settle(face); }

    static void settle(Group visual) {
        visual.setOrigin(Align.center);
        visual.setScale(0.95f);
        visual.addAction(Actions.scaleTo(1, 1, 0.075f, Interpolation.pow2Out));
    }

    public Skill skill() { return skill; }

    public static int total(Skill skill, EffectType type) {
        int total = 0;
        for (Effect effect : skill.getEffects()) if (effect.getType() == type) total += effect.getValue();
        return total;
    }

    public static Color elementColor(Element element) {
        return switch (element) {
            case FIRE -> rgb(0xff, 0x8a, 0x3d);
            case POISON -> rgb(0xa6, 0xe6, 0x59);
            case ICE -> rgb(0x8c, 0xd9, 0xff);
            case LIGHTNING -> rgb(0xff, 0xe1, 0x6d);
            case DARK -> rgb(0xbf, 0x8c, 0xff);
            case NATURE -> RECOVERY;
            case NONE -> TEXT_DIM;
        };
    }

    public static Color priceColor(Preview price) {
        return switch (StagingCost.of(price)) {
            case NORMAL -> rgb(0x82, 0xd7, 0xff);
            case FREE_OR_REDUCED -> rgb(0x77, 0xf5, 0x99);
            case BORROW -> DEBT;
            case UNAFFORDABLE -> rgb(0xff, 0x69, 0x72);
        };
    }

    private void text(Label.LabelStyle style, String text, Color color, float x, float y, float w, int align) {
        Label label = new Label(text, style);
        label.setColor(color);
        label.setAlignment(align);
        label.setBounds(x, y, w, 0.38f);
        if (label.getPrefWidth() > w) label.setFontScale(style.font.getScaleX() * w / label.getPrefWidth());
        face.addActor(label);
    }

    /** Horizontal reflow and vertical focus are independent and may be retargeted together. */
    public void reflow(float from, float to) {
        reflowFrom = from;
        reflowTo = to;
        reflowAge = 0;
        setX(from);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (reflowFrom == reflowTo || reflowAge >= REFLOW) return;
        reflowAge = Math.min(REFLOW, reflowAge + delta);
        setX(Interpolation.pow3Out.apply(reflowFrom, reflowTo, reflowAge / REFLOW));
    }

    public void lift(boolean active) {
        clearActions();
        addAction(Actions.moveBy(0, Y + (active ? LIFT : 0) - getY(), 0.095f, Interpolation.pow3Out));
    }

    /** A detached card can finish its journey independently of its old row or column. */
    public void detach() {
        revealed = HEIGHT;
        remove();
        clearActions();
        face.clearActions();
        face.setScale(1);
        face.setPosition(0, 0);
        face.getColor().a = 1;
        reflowAge = REFLOW;
        setVisible(true);
        setOrigin(Align.center);
    }

    public void enter(float elapsed, int index) {
        float delay = 0.05f * index - elapsed;
        float duration = 0.30f + Math.min(0, delay);
        if (duration <= 0) return;
        face.getColor().a = 1f - duration / 0.30f;
        face.addAction(Actions.sequence(Actions.delay(Math.max(0, delay)), Actions.fadeIn(duration)));
    }

    public void reject() {
        face.clearActions();
        face.setScale(1);
        face.getColor().a = 1f;
        face.setX(0);
        face.addAction(Actions.sequence(
            Actions.moveTo(-0.055f, 0f, 0.025f),
            Actions.moveTo(0.055f, 0f, 0.040f),
            Actions.moveTo(-0.035f, 0f, 0.035f),
            Actions.moveTo(0.020f, 0f, 0.030f),
            Actions.moveTo(0f, 0f, 0.025f)));
    }
}
