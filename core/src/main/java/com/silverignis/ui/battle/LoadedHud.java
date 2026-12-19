package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.silverignis.components.Caster;
import com.silverignis.systems.Encounter;
import com.silverignis.input.GameAction;
import com.silverignis.input.InputPrompts;
import com.silverignis.ui.UiUtil;
import com.silverignis.ui.cards.CardEffect;
import com.silverignis.ui.cards.CardEffectRenderer;
import com.silverignis.ui.cards.SkillCard;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

import java.util.ArrayList;
import java.util.List;

import static com.badlogic.gdx.scenes.scene2d.actions.Actions.*;
import static com.silverignis.ui.cards.SkillCardStyle.*;
import static com.silverignis.ui.theme.UiMotion.*;
import static com.silverignis.ui.theme.UiSpacing.*;

/** Persistent burst queue in fire order. Only an explicit burst command starts fly-out. */
public class LoadedHud extends Group {

    private static final float ANCHOR_X = ACTION_LEFT + 4 * (COMBAT.width() + ACTION_GAP); // past SlotsHud's 3 columns + BasicAttackHud
    private static final float WIDTH    = 1.0f;
    private static final float TOP_Y    = ACTION_Y + ACTION_RAISE + COMBAT.height();      // SlotsHud's raised Y card top
    private static final float FADE_H   = 1.0f;
    private static final float HINT_PAD = 0.06f;
    private static final float MARGIN_B = 0.2f;

    private static final float SLIVER_MAX = 0.30f, SLIVER_MIN = 0.06f;

    private static final Color TRAY_FILL  = UiTheme.withA(UiTheme.SURF_LOW, 0.6f);
    private static final float GLOW_ALPHA = 0.5f;
    private static final float GLOW_LERP  = 10f;

    private final RoundedRectShader shader;
    private final CardEffectRenderer effects;
    private final List<SkillCard> queue = new ArrayList<>();
    private final Label.LabelStyle style;
    private final Bezel tray;
    private final Label hint;
    private boolean loading;
    private String loadKey;
    private String burstHint;
    private String loadHint;
    private final Group flying = new Group();
    private final Group cards = new Group();
    private final Color glow = UiTheme.withA(UiTheme.CYAN, 0f);
    private final float cardsTop;
    private List<Caster.LoadedSkill> shown = List.of();

    public LoadedHud(RoundedRectShader shader, Label.LabelStyle style, CardEffectRenderer effects) {
        this.shader = shader;
        this.effects = effects;
        setPosition(ANCHOR_X, 0f);

        this.style = style;

        tray = new Bezel(shader).fill(TRAY_FILL).border(UiTheme.OUTLINE_V_60, UiTheme.BORDER)
                .radius(UiTheme.CORNER_RADIUS).fade(FADE_H);
        tray.setBounds(0f, 0f, WIDTH, TOP_Y);
        addActor(tray);

        hint = new Label("LOAD", style);
        hint.pack();
        hint.setPosition((WIDTH - hint.getWidth()) / 2f, TOP_Y - HINT_PAD - hint.getHeight());
        addActor(hint);
        cardsTop = hint.getY() - HINT_PAD;

        addActor(flying);
        addActor(cards);
    }

    /** Sync with the caster's loaded queue; call once per frame before the stage acts. */
    public void refresh(Caster caster, boolean loading, InputPrompts prompts, boolean tucked, Encounter battle) {
        flying.setVisible(!tucked);
        hint.setVisible(!tucked);
        this.loading = loading && !tucked;
        String key = prompts.label(GameAction.LOAD_MODIFIER);
        if (!key.equals(loadKey)) {
            loadKey = key;
            loadHint = key + " LOAD";
            burstHint = prompts.label(GameAction.EXECUTE_BURST) + " BURST";
        }
        String text = loading ? "LOADING" : caster.areSkillsLoaded() ? burstHint : loadHint;
        if (!text.contentEquals(hint.getText())) {
            hint.setText(text);
            hint.pack();
            hint.setX((WIDTH - hint.getWidth()) / 2f);
        }
        hint.setColor(loading ? UiTheme.CYAN : UiTheme.TEXT_DIM);

        List<Caster.LoadedSkill> loaded = caster.loadedView();
        if (!loaded.equals(shown)) {
            if (loaded.isEmpty()) flyOut();
            else syncCards(loaded);
            shown = List.copyOf(loaded);
        }
        for (int i = 0; i < queue.size(); i++) {
            if (tucked) queue.get(i).clearEffect();
            else queue.get(i).setEffect(CardEffect.queued(loaded.get(i).skill(), i, battle));
            queue.get(i).setPrompt(prompts.slot(loaded.get(i).from()));
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        glow.a = MathUtils.lerp(glow.a, loading ? GLOW_ALPHA : 0f, Math.min(1f, GLOW_LERP * delta));
        tray.glow(glow.a < 0.01f ? null : glow, UiTheme.GLOW_WIDTH);
    }

    private void syncCards(List<Caster.LoadedSkill> loaded) {
        while (queue.size() > loaded.size()) queue.removeLast().remove();
        while (queue.size() < loaded.size()) {
            SkillCard card = new SkillCard(shader, style, LOADED, SkillCard.Face.LOADED, effects);
            queue.add(card);
            cards.addActorAt(0, card);
            card.getColor().a = 0f;
            card.setX((WIDTH - LOADED.width()) / 2f - 0.18f);
            card.addAction(parallel(fadeIn(0.10f), Actions.moveBy(0.18f, 0, 0.13f, Interpolation.pow2Out)));
        }
        float top = cardsTop - LOADED.height();
        float space = top - MARGIN_B;
        // Switch to uniform spacing when even the minimum slivers would overflow.
        float step = space / Math.max(1, queue.size() - 1);
        float[] offsets = SLIVER_MAX + (queue.size() - 2) * SLIVER_MIN > space
            ? null : UiUtil.stackOffsets(queue.size(), space, SLIVER_MAX, SLIVER_MIN);
        for (int i = 0; i < queue.size(); i++) {
            SkillCard card = queue.get(i);
            card.setSkill(loaded.get(i).skill());
            card.setY(top - (offsets == null ? step * i : offsets[i]));
        }
    }

    /** The burst fired: every card rides up to the hint and vanishes there. */
    private void flyOut() {
        queue.clear();
        while (cards.hasChildren()) {
            Actor c = cards.getChild(0);
            c.clearActions();
            c.getColor().a = 1f;
            flying.addActor(c);
            c.addAction(sequence(
                parallel(moveTo(c.getX(), cardsTop, BURST_FLY, Interpolation.pow2In),
                         sequence(delay(BURST_FLY - BURST_FADE), fadeOut(BURST_FADE))),
                Actions.removeActor()));
        }
    }
}
