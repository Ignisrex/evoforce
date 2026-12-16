package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.silverignis.assets.GeneratedAssets;
import com.silverignis.components.Caster;
import com.silverignis.entities.Player;
import com.silverignis.skills.Skill;
import com.silverignis.ui.components.InputPrompt;
import com.silverignis.ui.theme.UiTheme;

import static com.silverignis.ui.cards.SkillCardStyle.COMBAT;
import static com.silverignis.ui.theme.UiSpacing.*;

/**
 * Always-on HUD that draws the player's basic-attack skill — the icon held in
 * {@code player.getBasicAttack()} — one slot-gap to the right of the X/Y/B
 * column in {@link SlotsHud}. When the skill is on cooldown, a translucent
 * black veil fills the top of the icon and drains downward as the remaining
 * cooldown shrinks.
 */
public class BasicAttackHud extends Group {

    private static final float ICON_W = COMBAT.width();
    private static final float ICON_H = COMBAT.height();
    private final InputPrompt prompt;
    private Skill skill;
    private float remaining;

    private static final Color CARD_BG       = new Color(0.08f, 0.08f, 0.12f, 0.92f);
    private static final Color SHADOW        = new Color(0f, 0f, 0f, 0.35f);
    private static final Color COOLDOWN_VEIL = new Color(0f, 0f, 0f, 0.55f);
    private static final float SHADOW_OFF    = 0.045f;

    private final Texture pixel;
    private final Texture card;
    private final Texture frame;

    public BasicAttackHud(GeneratedAssets generated, Label.LabelStyle style) {
        setBounds(ACTION_LEFT + 3 * (ICON_W + ACTION_GAP), ACTION_Y, ICON_W, ICON_H);
        prompt = new InputPrompt(style, ICON_W - COMBAT.promptInset(), COMBAT.promptBottom());
        prompt.setColor(UiTheme.GOLD);
        addActor(prompt);
        this.pixel = generated.pixel();
        this.card  = generated.card();
        this.frame = generated.cardFrame();
    }

    public void refresh(Player player, String key) {
        skill = player.getBasicAttack();
        remaining = player.getCaster().basicAttackRemaining();
        prompt.showKey(key);
    }

    @Override
    protected void drawChildren(Batch batch, float parentAlpha) {
        float x = 0f;
        float y = 0f;
        float prev = batch.getPackedColor();
        float alpha = parentAlpha * getColor().a;

        batch.setColor(SHADOW.r, SHADOW.g, SHADOW.b, SHADOW.a * alpha);
        batch.draw(card, x + SHADOW_OFF, y - SHADOW_OFF, ICON_W, ICON_H);
        batch.setColor(CARD_BG.r, CARD_BG.g, CARD_BG.b, CARD_BG.a * alpha);
        batch.draw(card, x, y, ICON_W, ICON_H);

        if (skill != null && skill.getIcon() != null) {
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(skill.getIcon(), x, y, ICON_W, ICON_H);

            if (remaining > 0f) {
                float frac = Math.min(1f, remaining / Caster.BASIC_ATTACK_COOLDOWN);
                batch.setColor(COOLDOWN_VEIL.r, COOLDOWN_VEIL.g, COOLDOWN_VEIL.b, COOLDOWN_VEIL.a * alpha);
                // ponytail: square veil over a rounded card; inset hides the corner overhang.
                float inset = 0.03f;
                batch.draw(pixel, x + inset, y + ICON_H * (1f - frac), ICON_W - 2 * inset,
                    ICON_H * frac - (frac >= 1f ? inset : 0f));
            }
        }

        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(frame, x, y, ICON_W, ICON_H);

        batch.setPackedColor(prev);
        super.drawChildren(batch, parentAlpha);
    }

}
