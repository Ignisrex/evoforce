package com.silverignis.ui.battle;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.silverignis.components.Caster;
import com.silverignis.entities.Player;
import com.silverignis.skills.Skill;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.ui.cards.SkillCard;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

import static com.silverignis.ui.cards.SkillCardStyle.COMBAT;
import static com.silverignis.ui.theme.UiSpacing.*;

/** The basic attack shares the slot frame. Only the artwork dims during recovery. */
public final class BasicAttackHud extends Group {
    private static final float WIDTH = COMBAT.width() - 2f * COMBAT.inset();
    private static final float HEIGHT = .032f;
    private final SkillCard card;
    private final Bezel track;
    private final Bezel fill;
    private Skill skill;

    public BasicAttackHud(RoundedRectShader shader, Label.LabelStyle style) {
        setBounds(ACTION_LEFT + SlotKey.values().length * (COMBAT.width() + ACTION_GAP),
            ACTION_Y, COMBAT.width(), COMBAT.height());
        card = new SkillCard(shader, style, COMBAT, SkillCard.Face.TOP, null);
        addActor(card);

        float y = COMBAT.height() - (COMBAT.inset() + HEIGHT) / 2f;
        track = new Bezel(shader).fill(UiTheme.SURF_LOW).radius(HEIGHT / 2f);
        track.setBounds(COMBAT.inset(), y, WIDTH, HEIGHT);
        addActor(track);
        fill = new Bezel(shader).fill(UiTheme.CYAN).radius(HEIGHT / 2f);
        fill.setBounds(COMBAT.inset(), y, WIDTH, HEIGHT);
        addActor(fill);
    }

    public void refresh(Player player, String key) {
        if (skill != player.getBasicAttack()) {
            skill = player.getBasicAttack();
            card.setSkill(skill);
        }
        card.setPrompt(key);
        float remaining = player.getCaster().basicAttackRemaining();
        boolean cooling = skill != null && remaining > 0f;
        track.setVisible(cooling);
        float progress = Math.max(0f, 1f - remaining / Caster.BASIC_ATTACK_COOLDOWN);
        fill.setVisible(cooling && progress > 0f);
        fill.setWidth(WIDTH * progress);
        card.setIconAlpha(cooling ? .45f + .35f * progress : 1f);
    }
}
