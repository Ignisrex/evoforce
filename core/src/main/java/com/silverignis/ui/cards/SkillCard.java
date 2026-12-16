package com.silverignis.ui.cards;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.silverignis.skills.Skill;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.InputPrompt;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

/** Stable layers in draw order. Conditional frames sit between icon and prompt. */
public final class SkillCard extends Group {
    public enum Face { TOP, SLIVER, LOADED }

    private final Bezel bezel;
    private final Image icon = new Image();
    private final InputPrompt prompt;
    private final Face face;
    private final CardEffectFrame effect;
    private Skill skill;
    private boolean accented;

    public SkillCard(RoundedRectShader shader, Label.LabelStyle label, SkillCardStyle style, Face face,
                     CardEffectRenderer renderer) {
        this.face = face;
        setSize(style.width(), style.height());
        bezel = new Bezel(shader).radius(UiTheme.CORNER_RADIUS);
        bezel.setBounds(0, 0, getWidth(), getHeight());
        addActor(bezel);
        float inset = style.inset();
        icon.setBounds(inset, inset, getWidth() - 2 * inset, getHeight() - 2 * inset);
        addActor(icon);
        effect = renderer == null ? null : new CardEffectFrame(renderer);
        if (effect != null) {
            effect.setSize(getWidth(), getHeight());
            addActor(effect);
        }
        prompt = new InputPrompt(label, getWidth() - style.promptInset(), style.promptBottom());
        addActor(prompt);
        setSkill(null);
    }

    public void setSkill(Skill next) {
        if (skill != next) {
            skill = next;
            if (effect != null) effect.resetFrame();
            icon.setDrawable(next == null || next.getIcon() == null ? null : new TextureRegionDrawable(next.getIcon()));
        }
        updateBezel();
        prompt.setColor(next == null ? UiTheme.OUTLINE : UiTheme.TEXT);
    }

    private void updateBezel() {
        boolean highlighted = face == Face.TOP && skill != null && !accented;
        bezel.fill(skill == null ? UiTheme.SURF_LOW : face == Face.SLIVER ? UiTheme.CARD_70 : UiTheme.CARD)
            .border(highlighted ? UiTheme.SLOT_EDGE : UiTheme.OUTLINE_V_60, UiTheme.BORDER);
    }

    public void setEffect(CardEffect next) {
        if (effect == null) return;
        effect.show(next);
        boolean active = next != CardEffect.NONE;
        if (accented != active) {
            accented = active;
            updateBezel();
        }
    }

    public void clearEffect() {
        setEffect(CardEffect.NONE);
        if (effect != null) effect.resetFrame();
    }

    public void setPrompt(String text) {
        prompt.showKey(text);
    }
}
