package com.silverignis.ui.battle;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.silverignis.systems.Encounter;
import com.silverignis.input.InputPrompts;
import com.silverignis.skills.Skill;
import com.silverignis.skills.slots.SkillSlots;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.ui.UiUtil;
import com.silverignis.ui.cards.CardEffect;
import com.silverignis.ui.cards.CardEffectRenderer;
import com.silverignis.ui.cards.SkillCard;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.ui.cards.SkillCardStyle.COMBAT;
import static com.silverignis.ui.theme.UiSpacing.*;

public final class SlotsHud extends Group {
    private final SlotKey[] keys = SlotKey.values();
    private final SkillStackView[] views = new SkillStackView[keys.length];

    public SlotsHud(RoundedRectShader shader, Label.LabelStyle label, CardEffectRenderer effects) {
        for (int i = 0; i < keys.length; i++) {
            views[i] = new SkillStackView(shader, label, effects);
            views[i].setPosition(ACTION_LEFT + i * (COMBAT.width() + ACTION_GAP),
                ACTION_Y + (keys[i] == SlotKey.Y ? ACTION_RAISE : 0f));
            addActor(views[i]);
        }
    }

    public void refresh(SkillSlots slots, InputPrompts prompts, Encounter battle, boolean loading,
                        int loadedCount, boolean previewEnabled, boolean tucked, boolean castLocked) {
        for (int i = 0; i < keys.length; i++) {
            List<Skill> stack = slots.get(keys[i]).view();
            views[i].refresh(stack, prompts.slot(keys[i]));
            views[i].lock.setVisible(castLocked && !stack.isEmpty());
            // Keep brief step/recovery locks visually stable just like the reactive frames.
            views[i].getColor().a = tucked || previewEnabled || stack.isEmpty() ? 1f : 0.55f;
            // Mana and load position can change even when the cards stay put.
            if (tucked) {
                views[i].top.clearEffect();
                continue;
            }
            views[i].top.setEffect(stack.isEmpty() ? CardEffect.NONE
                : CardEffect.next(stack.getFirst(), battle, loading, loadedCount, previewEnabled));
        }
    }

    private static final class SkillStackView extends Group {
        private final RoundedRectShader shader;
        private final Label.LabelStyle label;
        private final SkillCard top;
        private final Group lock = new Group();
        private final Group badge = new Group();
        private final Label count;
        private final List<SkillCard> slivers = new ArrayList<>();
        private List<Skill> shown = List.of();

        SkillStackView(RoundedRectShader shader, Label.LabelStyle label, CardEffectRenderer effects) {
            this.shader = shader;
            this.label = label;
            top = new SkillCard(shader, label, COMBAT, SkillCard.Face.TOP, effects);
            addActor(top);
            Bezel backing = new Bezel(shader).fill(UiTheme.GLOSS)
                .border(UiTheme.OUTLINE_60, UiTheme.BORDER_THIN).radius(.05f);
            backing.setBounds(0, 0, 0.32f, 0.22f);
            badge.addActor(backing);
            count = new Label("", label);
            count.setColor(UiTheme.TEXT);
            count.setAlignment(Align.center);
            count.setBounds(0, 0, 0.32f, 0.22f);
            badge.addActor(count);
            badge.setPosition(-0.055f, COMBAT.height() - 0.15f);
            badge.setVisible(false);
            addActor(badge);

            // Keep the input prompt and stack count visible while casting is blocked.
            lock.setPosition(COMBAT.width() - .25f, COMBAT.height() - .25f);
            Bezel plate = new Bezel(shader).fill(UiTheme.GLOSS).radius(.045f);
            plate.setBounds(0f, 0f, .25f, .25f);
            Bezel shackle = new Bezel(shader).fill(UiTheme.GLOSS).border(UiTheme.WARNING, .023f).radius(.055f);
            shackle.setBounds(.068f, .095f, .114f, .125f);
            Bezel body = new Bezel(shader).fill(UiTheme.WARNING).radius(.018f);
            body.setBounds(.043f, .035f, .164f, .11f);
            lock.addActor(plate);
            lock.addActor(shackle);
            lock.addActor(body);
            lock.setVisible(false);
            addActor(lock);
        }

        void refresh(List<Skill> stack, String key) {
            top.setPrompt(key);
            if (shown.equals(stack)) return;
            shown = stack;
            badge.setVisible(stack.size() > 1);
            if (badge.isVisible()) count.setText("x" + stack.size());
            top.setSkill(stack.isEmpty() ? null : stack.getFirst());
            while (slivers.size() + 1 < stack.size()) {
                SkillCard card = new SkillCard(shader, label, COMBAT, SkillCard.Face.SLIVER, null);
                slivers.add(card);
                addActorAt(0, card);
            }
            float space = getY() - 0.1f;
            float[] offsets = UiUtil.stackOffsets(stack.size(), space, 0.44f, 0.06f);
            for (int i = 1; i <= slivers.size(); i++) {
                SkillCard card = slivers.get(i - 1);
                card.setVisible(i < stack.size() && offsets[i] <= space);
                if (!card.isVisible()) continue;
                card.setSkill(stack.get(i));
                card.setY(-offsets[i]);
                card.getColor().a = Math.max(0.35f, (float) Math.pow(0.85f, i));
            }
        }
    }
}
