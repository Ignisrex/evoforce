package com.silverignis.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.github.tommyettinger.textra.Font;
import com.silverignis.assets.GeneratedAssets;
import com.silverignis.glossary.Glossary;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.systems.Encounter;
import com.silverignis.ui.cards.CardEffect;
import com.silverignis.input.InputDevice;
import com.silverignis.ui.staging.StagingFooter;
import com.silverignis.ui.staging.StagingTransfers;
import com.silverignis.input.InputPrompts;
import com.silverignis.particles.Anchor;
import com.silverignis.particles.Channel;
import com.silverignis.particles.Drive;
import com.silverignis.particles.Emitter;
import com.silverignis.particles.EmitterHandle;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.Vfx;
import com.silverignis.render.RenderContext;
import com.silverignis.skills.Skill;
import com.silverignis.ui.staging.HandLayout;
import com.silverignis.ui.staging.SkillDetails;
import com.silverignis.ui.staging.StagingCard;
import com.silverignis.ui.staging.StagingTargetPreview;
import com.silverignis.ui.staging.CardArtwork;
import com.silverignis.ui.staging.StagingHand;
import com.silverignis.skills.effects.EffectType;
import com.silverignis.skills.elements.Element;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.systems.staging.StagingRules.Preview;
import com.silverignis.systems.staging.StagingSession;
import com.silverignis.traits.Trait;
import com.silverignis.ui.staging.StagingNavigator;
import com.silverignis.ui.staging.StagingHeader;
import com.silverignis.ui.staging.StagingBudget;
import com.silverignis.registry.Monster;
import com.silverignis.ui.staging.StatusDetails;
import com.silverignis.ui.staging.EffectSubject;
import com.silverignis.assets.GameAssets;
import com.silverignis.components.Team;
import com.silverignis.ui.staging.StagingNavigator.Modal;
import com.silverignis.ui.staging.StagingNavigator.Zone;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.BezelDrawable;
import com.silverignis.ui.staging.StagingStacks;
import com.silverignis.ui.staging.StackLayout;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

import java.util.List;

import static com.silverignis.ui.UiUtil.genFont;
import static com.silverignis.ui.UiUtil.markupFont;
import static com.silverignis.ui.UiUtil.newTable;
import static com.silverignis.ui.staging.StagingLayout.*;

/**
 * Persistent Scene2D layers for the paused staging draft. Navigation belongs to
 * StagingNavigator. Each layer owns its tables and uses stage-space coordinates.
 */
public class SkillSelectOverlay {

    // ── palette + shared metrics (single-sourced in UiTheme) ────────────────
    private static final Color CYAN      = UiTheme.CYAN;
    private static final Color CYAN_HI   = UiTheme.CYAN_HI;
    private static final Color GOLD      = UiTheme.GOLD;
    private static final Color TEXT      = UiTheme.TEXT;
    private static final Color TEXT_DIM  = UiTheme.TEXT_DIM;
    private static final Color OUTLINE   = UiTheme.OUTLINE;
    private static final Color STATBOX   = UiTheme.STATBOX;
    private static final float STAT_BOX_H = 0.72f, STAT_BOX_GAP = 0.15f;
    private static final Color OUTLINE_V = UiTheme.OUTLINE_V;
    private static final Color PANEL     = UiTheme.PANEL;
    private static final Color CARD      = UiTheme.CARD;
    private static final Color CARD_HI   = UiTheme.CARD_HI;
    private static final Color SURF_LOW  = UiTheme.SURF_LOW;
    private static final Color DIM       = UiTheme.DIM;

    private static final Color CYAN_45      = UiTheme.CYAN_45;
    private static final Color OUTLINE_80   = UiTheme.OUTLINE_80;

    private static final float BORDER        = UiTheme.BORDER;
    private static final float BORDER_THIN   = UiTheme.BORDER_THIN;
    private static final float BORDER_HEAVY  = UiTheme.BORDER_HEAVY;
    private static final float CORNER_RADIUS = UiTheme.CORNER_RADIUS;
    private static final float CURSOR_GLOW_WIDTH = 0.115f;
    private static final float PANEL_PAD    = 0.28f;
    private static final float GAP          = 0.14f;          // slot stacks + tray chips

    // ── layout anchors (16x9 world units) ───────────────────────────────────
    private static final float OPERATOR_X = StagingHeader.X, OPERATOR_TOP = StagingHeader.TOP;
    private static final float OPERATOR_W = StagingHeader.SIDE, OPERATOR_H = StagingHeader.HEIGHT;
    private static final float DETAIL_IMAGE_HEIGHT = 0.63f;
    private static final float CURSOR_INSET = 0.05f, CURSOR_GLIDE_DUR = 0.095f;
    private static final float SHOW_DUR = 0.22f;                    // fade-in on open
    private static final float HIDE_DUR = 0.18f, HIDE_SINK = 0.25f; // fade + sink on close

    private final Viewport viewport;
    private final Texture pixel;
    private final RoundedRectShader roundedRect;
    private final CardArtwork artwork;
    private final StagingTargetPreview targetPreview;
    private final Stage stage;
    private final Group hud = new Group();
    private final StagingHeader header;
    private final StagingHand tray;
    private final Group detail = new Group();
    private final StagingStacks stacks;
    private final Group dialogs = new Group();
    private Encounter encounter;
    private int revision = -1;
    private Skill shownSkill;
    private Zone shownZone;
    private Preview shownPrice;
    private InputDevice shownDevice;
    private Modal shownModal;
    private int shownInspection, shownSubject;
    private boolean shownChoice;

    private final Bezel cursorBezel; // persistent so it can glide via Actions
    private final StagingFooter footer;

    private final BitmapFont titleFont, bodyFont, statFont, labelFont, tinyFont;
    private final Label.LabelStyle titleStyle, bodyStyle, statStyle, labelStyle, tinyStyle;
    // Markup-capable views of bodyFont/tinyFont (shared textures; only the BitmapFonts are disposed).
    private final Font bodyMarkup, tinyMarkup, detailMarkup;
    private final BezelDrawable glassBg, glossBg, statBoxBg;

    // Menu particles: screen-space engine drawn between the panels and the cursor.
    private final ParticleEngine particles = new ParticleEngine();
    private final RenderContext particleCtx;
    private EmitterHandle ambientLeft, ambientTray; // continuous motes; live while the menu shows
    private EmitterHandle detailWisps;              // element motes on the highlighted portrait
    private Skill lastHighlighted;

    private float timeSinceOpen;              // drives the cascade
    private final StagingTransfers transfers;
    // Selection-cursor target set during a build pass; drives the gliding highlight.
    private boolean cursorTargetSet;
    private float cursorTargetX, cursorTargetY, cursorTargetW, cursorTargetH;
    private float cursorDestX, cursorDestY, cursorDestW, cursorDestH;
    private boolean cursorNeedsSnap = true;

    private final InputPrompts prompts;
    private final GameAssets assets;
    private final BitmapFont effectFont, effectTitleFont;
    private final Label.LabelStyle effectStyle, effectTitleStyle;
    private final Font effectMarkup;

    public SkillSelectOverlay(GeneratedAssets generated, Viewport viewport, SpriteBatch batch, InputPrompts prompts,
                              GameAssets assets, Monster species) {
        this.assets = assets;
        this.prompts = prompts;
        this.viewport = viewport;
        this.pixel = generated.pixel();
        this.artwork = new CardArtwork(pixel);
        this.roundedRect = new RoundedRectShader(pixel);
        this.stage = new Stage(viewport, batch);
        this.particleCtx = RenderContext.screenSpace(batch);

        float worldScale = viewport.getWorldHeight() / viewport.getScreenHeight();
        FreeTypeFontGenerator grotesk  = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/SpaceGrotesk-Variable.ttf"));
        FreeTypeFontGenerator monoBold = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/JetBrainsMono-Bold.ttf"));
        FreeTypeFontGenerator monoMed  = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/JetBrainsMono-Medium.ttf"));
        titleFont = genFont(grotesk,  30, worldScale);
        bodyFont  = genFont(monoBold, 17, worldScale);
        statFont  = genFont(monoBold, 22, worldScale);
        labelFont = genFont(monoMed,  16, worldScale);
        tinyFont  = genFont(monoBold, 16, worldScale);
        // Bound the height of wrapped prose on smaller screens, sharing the body atlas.
        float proseScale = Math.min(1f, viewport.getWorldHeight() / (960f * worldScale));
        detailMarkup = markupFont(bodyFont).scale(proseScale, proseScale);
        // Rasterize at the viewport resolution, keeping the same visual size from 1080p to 4K.
        effectFont = genFont(monoBold, Math.round(.175f / worldScale), worldScale);
        effectStyle = new Label.LabelStyle(effectFont, Color.WHITE);
        effectTitleFont = genFont(grotesk, Math.round(.25f / worldScale), worldScale);
        effectTitleStyle = new Label.LabelStyle(effectTitleFont, Color.WHITE);
        effectMarkup = markupFont(effectFont);
        grotesk.dispose(); monoBold.dispose(); monoMed.dispose();
        bodyMarkup = markupFont(bodyFont);
        tinyMarkup = markupFont(tinyFont);

        titleStyle = new Label.LabelStyle(titleFont, Color.WHITE);
        bodyStyle  = new Label.LabelStyle(bodyFont,  Color.WHITE);
        statStyle  = new Label.LabelStyle(statFont,  Color.WHITE);
        labelStyle = new Label.LabelStyle(labelFont, Color.WHITE);
        tinyStyle  = new Label.LabelStyle(tinyFont,  Color.WHITE);

        glassBg   = new BezelDrawable(roundedRect, PANEL, CYAN_45, BORDER, CORNER_RADIUS,
                                      withA(CYAN, 0.09f), 0.08f);
        glossBg   = new BezelDrawable(roundedRect, UiTheme.GLOSS, CYAN_45, BORDER, CORNER_RADIUS,
                                      withA(CYAN, 0.09f), 0.08f);
        statBoxBg = new BezelDrawable(roundedRect, STATBOX, OUTLINE_V, BORDER_THIN, CORNER_RADIUS);
        tray = new StagingHand(tinyStyle);
        header = new StagingHeader(roundedRect, pixel, assets, species, titleStyle, statStyle, tinyStyle, effectStyle);

        stacks = new StagingStacks(roundedRect, pixel, tinyStyle, prompts, artwork);
        transfers = new StagingTransfers((skill, x, y, width, height) ->
            Vfx.menuAssignBurst(skill.getElement()).play(particles,
                Anchor.rim(x, 0f, y, width / 2f, height / 2f), Drive.FULL, Channel.MENU));

        stage.addActor(hud);
        rect(hud, 0f, 0f, viewport.getWorldWidth(), viewport.getWorldHeight()).fill(new Color(0.018f, 0.036f, 0.082f, 0.72f));
        rect(hud, 0, 0, WIDTH, HEIGHT).fill(new Color(0.01f, 0.02f, 0.055f, 0.36f)).fade(HEIGHT);
        hud.addActor(header);
        targetPreview = new StagingTargetPreview(roundedRect, pixel, tinyStyle);
        hud.addActor(targetPreview);
        for (Group layer : List.of(detail, stacks, tray, transfers, dialogs)) {
            layer.setTransform(false);
            hud.addActor(layer);
        }
        stage.addActor(new ParticleLayer());
        cursorBezel = new Bezel(roundedRect).radius(CORNER_RADIUS)
            .border(GOLD, BORDER).glow(withA(GOLD, 0.43f), CURSOR_GLOW_WIDTH);
        cursorBezel.setVisible(false);
        stage.addActor(cursorBezel);
        footer = new StagingFooter(roundedRect, tinyStyle, prompts);
        stage.addActor(footer);
    }

    private Preview forecastPrice;

    public void reject(Skill skill) {
        tray.reject(skill);
    }

    public void onShow(Encounter encounter) {
        this.encounter = encounter;
        header.showTurn(encounter.turns().number());
        revision = -1;
        targetPreview.show(null, false);
        footer.reset();
        transfers.finish();
        hud.clearActions();
        hud.setPosition(0f, 0f); // undo any exit sink
        hud.getColor().a = 0f;
        hud.addAction(Actions.fadeIn(SHOW_DUR, Interpolation.pow2Out));
        cursorBezel.clearActions();
        cursorBezel.getColor().a = 1f;
        cursorNeedsSnap = true;
        timeSinceOpen = 0f;
        particles.clear(Channel.MENU);
        lastHighlighted = null;
        startAmbientMotes();
    }

    /**
     * Fade-and-sink exit; runs {@code onComplete} once it finishes. The caller
     * must keep ticking {@link #act} (and stop calling {@link #refresh}) until
     * then, so the exit Actions can play out.
     */
    public void onHide(Runnable onComplete) {
        stopMenuEmitters();
        transfers.finish();
        cursorBezel.clearActions();
        cursorBezel.addAction(Actions.fadeOut(HIDE_DUR, Interpolation.pow2In));
        hud.clearActions();
        hud.addAction(Actions.sequence(
                Actions.parallel(
                        Actions.fadeOut(HIDE_DUR, Interpolation.pow2In),
                        Actions.moveBy(0f, -HIDE_SINK, HIDE_DUR, Interpolation.pow2In)),
                Actions.run(onComplete)));
    }

    public void act(float delta) {
        timeSinceOpen += delta;
        particles.update(delta);
        artwork.advance(delta);
        stage.act(delta);
        footer.getColor().a = hud.getColor().a;
        if (tray.tracking() && cursorBezel.isVisible()) {
            cursorBezel.setPosition(tray.selectedX() - CURSOR_INSET, tray.selectedY() - CURSOR_INSET);
        }
    }

    public void draw() {
        stage.draw();
    }

    public void refresh(StagingSession session, StagingNavigator nav, List<Trait> traits, List<EffectSubject> subjects) {
        List<Skill> hand = session.hand();
        int handCursor = nav.handIndex();
        boolean inSlots = nav.zone() == Zone.STACKS;
        boolean detailFocused = nav.zone() == Zone.DETAIL;
        boolean operatorFocused = nav.zone() == Zone.OPERATOR;
        boolean effectsFocused = nav.zone() == Zone.EFFECTS;
        boolean inspectorOpen = nav.modal() == Modal.TRAITS || nav.modal() == Modal.EFFECTS;
        boolean confirmOpen = nav.modal() == Modal.COMMIT || nav.modal() == Modal.CANCEL;
        int inspectionIndex = nav.inspectionIndex();
        Skill highlighted = switch (nav.zone()) {
            case OPERATOR, EFFECTS -> null;
            case STACKS -> session.stack(nav.slot()).isEmpty() ? null : session.stack(nav.slot()).get(nav.depth());
            case HAND, DETAIL -> hand.isEmpty() ? null : hand.get(handCursor);
        };
        footer.refresh(session, nav);
        if (nav.tucked() || nav.modal() != Modal.NONE) transfers.finish();
        if (nav.tucked()) {
            hud.setVisible(false);
            cursorBezel.setVisible(false);
            cursorNeedsSnap = true;
            stopMenuEmitters(); // battlefield view — let live motes drain, spawn no more
            return;
        }
        boolean returning = !hud.isVisible();
        hud.setVisible(true);
        if (ambientLeft == null) startAmbientMotes();
        refreshDetailWisps(highlighted);

        boolean edited = revision != session.revision();
        boolean animateEdit = edited && revision >= 0 && !returning && nav.modal() == Modal.NONE;
        if (animateEdit) transfers.capture(tray, stacks);
        boolean deviceChanged = shownDevice != prompts.device();
        shownDevice = prompts.device();
        if (edited) {
            header.refreshDraft(session, traits.size(), subjects.getFirst().effects());
            tray.reset(hand.size(), handCursor, revision < 0);
            for (int i = 0; i < hand.size(); i++) {
                StagingCard card = new StagingCard(hand.get(i), session.preview(i), artwork, tinyStyle, statStyle);
                tray.addCard(card);
                if (revision < 0) card.enter(timeSinceOpen, i);
            }
        }
        if (edited || deviceChanged) {
            stacks.refresh(session, revision < 0);
        }

        Preview price = highlighted == null || inSlots ? null : session.preview(handCursor);
        Preview forecast = nav.modal() == Modal.NONE ? price : null;
        if (edited || forecastPrice != forecast) {
            header.preview(session, forecast, revision < 0 || returning);
            forecastPrice = forecast;
        }
        boolean selectionChanged = highlighted != shownSkill || price != shownPrice;
        if (edited || selectionChanged || highlighted == null && shownZone != nav.zone()) {
            detail.clearChildren();
            buildDetail(highlighted, price, nav.zone());
            shownZone = nav.zone();
            shownSkill = highlighted;
            shownPrice = price;
        }
        boolean modalChanged = edited || shownModal != nav.modal() || shownInspection != inspectionIndex
            || shownSubject != nav.subjectIndex() || shownChoice != nav.rightChoice();
        Skill previewSkill = nav.modal() == Modal.NONE ? highlighted : null;
        targetPreview.show(previewSkill, previewSkill != null && CardEffect.cultivated(previewSkill, encounter));
        detail.setVisible(!inspectorOpen);
        stacks.setVisible(!inspectorOpen);
        float stackY = stacks.focus(nav);
        if (modalChanged) {
            dialogs.clearChildren();
            cursorTargetSet = false;
            if (inspectorOpen) buildInspector(nav, traits, subjects, session.reservedChill());
            if (confirmOpen) buildConfirm(nav.modal(), nav.rightChoice(), session);
            shownModal = nav.modal();
            shownInspection = inspectionIndex;
            shownSubject = nav.subjectIndex();
            shownChoice = nav.rightChoice();
        }
        revision = session.revision();
        float cardX = tray.focus(handCursor, nav.zone() == Zone.HAND && nav.modal() == Modal.NONE);
        if (nav.modal() == Modal.NONE) {
            cursorTargetSet = false;
            if (operatorFocused) target(OPERATOR_X, OPERATOR_TOP - OPERATOR_H, OPERATOR_W, OPERATOR_H);
            else if (effectsFocused) target(viewport.getWorldWidth() - OPERATOR_X - OPERATOR_W,
                OPERATOR_TOP - OPERATOR_H, OPERATOR_W, OPERATOR_H);
            else if (detailFocused) target(DETAIL_X, DETAIL_Y, DETAIL_W, DETAIL_H);
            else if (inSlots) {
                // Keep the outline off adjacent title strips in a compressed stack.
                target(StackLayout.x(nav.slotIndex()), stackY + CURSOR_INSET,
                    StackLayout.WIDTH, StackLayout.HEIGHT - 2 * CURSOR_INSET);
            }
            else if (!hand.isEmpty()) {
                target(cardX, HandLayout.Y + HandLayout.LIFT, HandLayout.WIDTH, HandLayout.HEIGHT);
            }
        }
        if (animateEdit) {
            transfers.reconcile(tray, stacks);
            if (tray.tracking()) cursorNeedsSnap = true;
        }
        updateCursor();
    }

    private void buildConfirm(Modal modal, boolean rightChoice, StagingSession session) {
        boolean leaving = modal == Modal.CANCEL;
        float worldW = viewport.getWorldWidth(), worldH = viewport.getWorldHeight();
        float btnH = 0.54f;
        rect(dialogs, 0f, 0f, worldW, worldH).fill(DIM);
        Table box = glassPanel(dialogs, 0f, 0f, 0f, 0f, 0.38f);
        box.setBackground(glossBg);
        box.add(label(titleStyle, leaving ? "Leave staging?" : "Review loadout", leaving ? UiTheme.WARNING : CYAN)).row();
        box.add(divider()).growX().height(BORDER_THIN).padTop(0.18f).padBottom(0.18f).row();
        if (leaving) {
            box.add(label(bodyStyle, "Discard this draft and keep your previous loadout.", TEXT)).row();
            if (session.reservedChill() > 0 || session.projectedDebt() > 0)
                box.add(label(tinyStyle, "No Chill spent or new debt incurred.", UiTheme.RECOVERY)).padTop(GAP).row();
        } else {
            String summary = session.used() == 0 ? "No skills staged" :
                session.used() + " / " + session.capacity() + " skills staged";
            box.add(label(bodyStyle, summary, session.used() == 0 ? UiTheme.WARNING : TEXT)).row();
            if (session.reservedChill() > 0)
                box.add(label(tinyStyle, "Spend " + session.reservedChill() + " Chill", CYAN_HI)).padTop(GAP).row();
            if (session.projectedDebt() > 0)
                box.add(label(tinyStyle, "Take on " + StagingBudget.debtText(session.projectedDebt()) + " MP of debt",
                    UiTheme.DEBT)).padTop(GAP).row();
        }
        box.add(label(tinyStyle, "Combat begins with an empty mana bar.", TEXT_DIM)).padTop(0.20f).row();
        box.add().height(btnH).padTop(0.30f);
        float w = box.getPrefWidth(), h = box.getPrefHeight();
        float x = (worldW - w) / 2f, y = (worldH - h) / 2f;
        box.setBounds(x, y, w, h);

        float btnW = (w - 2 * PANEL_PAD - GAP) / 2f, btnY = y + PANEL_PAD;
        String[] names = leaving ? new String[]{"KEEP EDITING", "DISCARD & LEAVE"}
            : new String[]{"LOCK IN", "KEEP EDITING"};
        for (int i = 0; i < 2; i++) {
            boolean on = rightChoice == (i == 1);
            float bx = x + PANEL_PAD + i * (btnW + GAP);
            rect(dialogs, bx, btnY, btnW, btnH).fill(SURF_LOW).border(on ? GOLD : OUTLINE, BORDER).radius(CORNER_RADIUS);
            Label l = label(tinyStyle, names[i], on ? GOLD : TEXT_DIM);
            l.pack();
            l.setPosition(bx + (btnW - l.getWidth()) / 2f, btnY + (btnH - l.getHeight()) / 2f);
            dialogs.addActor(l);
            if (on) target(bx, btnY, btnW, btnH);
        }
    }

    private void buildDetail(Skill s, Preview price, Zone zone) {
        cornerBrackets(DETAIL_X, DETAIL_Y, DETAIL_W, DETAIL_H);
        Table panel = glassPanel(detail, DETAIL_X, DETAIL_Y, DETAIL_W, DETAIL_H, PANEL_PAD);
        panel.padTop(0.16f).padBottom(0.16f);
        panel.top();

        if (s == null) {
            String prompt = switch (zone) {
                case OPERATOR -> "OPERATOR TRAITS";
                case EFFECTS -> "ACTIVE EFFECTS";
                case STACKS -> "EMPTY STACK";
                default -> "HAND EMPTY";
            };
            panel.add(label(labelStyle, prompt, TEXT_DIM)).expand();
            return;
        }

        SkillDetails info = SkillDetails.describe(s.getDescription(), s.getEffects());
        Table heading = newTable();
        Group portrait = new Group();
        Color tint = StagingCard.elementColor(s.getElement());
        rect(portrait, 0, 0, DETAIL_IMAGE_HEIGHT, DETAIL_IMAGE_HEIGHT)
            .fill(CARD_HI).border(tint, BORDER).radius(CORNER_RADIUS);
        if (s.getIcon() != null) {
            float size = DETAIL_IMAGE_HEIGHT - 0.08f;
            icon(portrait, s.getIcon(), 0.04f, 0.04f, size, size, 1f);
        }
        heading.add(portrait).size(DETAIL_IMAGE_HEIGHT).padRight(GAP);
        Table identity = newTable();
        Label name = label(titleStyle, s.getDisplayName().toUpperCase(java.util.Locale.ROOT), CYAN);
        float titleWidth = DETAIL_W - 2 * PANEL_PAD - DETAIL_IMAGE_HEIGHT - GAP;
        if (name.getPrefWidth() > titleWidth)
            name.setFontScale(titleFont.getScaleX() * titleWidth / name.getPrefWidth());
        identity.add(name).left().row();
        Table meta = newTable();
        if (s.getElement() != Element.NONE)
            meta.add(label(labelStyle, s.getElement().name(), tint)).left().padRight(GAP);
        meta.add(label(labelStyle, s.getShape().name(), TEXT_DIM)).left().expandX();
        if (price != null) meta.add(label(labelStyle, price.cost() + " MP", StagingCard.priceColor(price))).right();
        identity.add(meta).growX().padTop(0.04f);
        heading.add(identity).growX();
        panel.add(heading).growX().row();

        panel.add(divider()).growX().height(BORDER_THIN).padTop(0.10f).row();

        WorldTextLabel description = markupLabel(Glossary.markup(s.getDescription()), detailMarkup);
        float textWidth = DETAIL_W - 2 * PANEL_PAD;
        description.setWidth(textWidth);
        panel.add(description).width(textWidth).padTop(0.10f).row();

        boolean first = true;
        for (Glossary.Term term : info.terms()) {
            boolean charged = term.name().equals("Overcharge")
                && s.getCondition() instanceof Keywords.Overcharge charge && charge.activeOn(encounter.turns().number());
            boolean grown = term.name().equals("Cultivate") && CardEffect.cultivated(s, encounter);
            String title = grown ? "[#a9ef86]Cultivate  ACTIVE[ ]"
                : charged ? "[#fff1bd]Overcharge  ACTIVE[ ]" : Glossary.markup(term.name());
            WorldTextLabel explanation = markupLabel(
                title + "  " + term.definition(), detailMarkup);
            explanation.setWidth(textWidth);
            panel.add(explanation).width(textWidth).padTop(first ? 0.15f : 0.10f).row();
            first = false;
        }

        panel.add().expandY().row();
        if (!info.statuses().isEmpty()) {
            Label summary = label(tinyStyle, String.join("   ", info.statuses()), TEXT);
            if (summary.getPrefWidth() <= textWidth) {
                panel.add(summary).left().padBottom(0.04f).row();
            } else {
                for (String status : info.statuses())
                    panel.add(label(tinyStyle, status, TEXT)).left().padBottom(0.04f).row();
            }
        }

        Table stats = newTable();
        stats.defaults().uniformX().growX().height(STAT_BOX_H);
        int damage = StagingCard.total(s, EffectType.DAMAGE);
        int healing = StagingCard.total(s, EffectType.HEAL);
        if (damage > 0) stats.add(statBox("BASE DMG", String.valueOf(damage))).padRight(STAT_BOX_GAP);
        else if (healing > 0) stats.add(statBox("HEAL", String.valueOf(healing))).padRight(STAT_BOX_GAP);
        stats.add(statBox("COOLDOWN", turns(s)));
        panel.add(stats).growX();
    }

    private Table statBox(String name, String value) {
        Table box = newTable();
        box.setBackground(statBoxBg);
        box.pad(0.10f, 0.12f, 0.10f, 0.12f);
        box.add(label(labelStyle, name, TEXT_DIM)).expand().left().top().row();
        box.add(label(statStyle, value, CYAN)).left().bottom();
        return box;
    }

    /** The list replaces only the middle band. Mana, effects and the draft hand stay visible. */
    private static Color teamColor(EffectSubject subject) {
        return subject.team() == Team.PLAYER ? CYAN : UiTheme.CRITICAL;
    }

    private void subjectStrip(List<EffectSubject> subjects, int selected, float x, float top) {
        int first = Math.clamp(selected - 2, 0, Math.max(0, subjects.size() - 5));
        for (int i = first; i < Math.min(first + 5, subjects.size()); i++) {
            float left = x + .22f + (i - first) * .89f;
            boolean active = i == selected;
            Color team = teamColor(subjects.get(i));
            rect(dialogs, left, top - 1.32f, .82f, .74f)
                .fill(new Color(CARD).lerp(team, active ? .34f : .20f)).radius(CORNER_RADIUS)
                .border(active ? GOLD : withA(team, .65f), active ? BORDER * 1.6f : BORDER);
            rect(dialogs, left + .12f, top - 1.29f, .58f, .04f).fill(team).radius(.02f);
            Image sprite = new Image(subjects.get(i).sprite());
            sprite.setScaling(com.badlogic.gdx.utils.Scaling.fit);
            sprite.setBounds(left + .05f, top - 1.29f, .72f, .68f);
            sprite.getColor().a = active ? 1f : .68f;
            dialogs.addActor(sprite);
        }
    }

    private void buildInspector(StagingNavigator nav, List<Trait> traits, List<EffectSubject> subjects, int reserved) {
        boolean effects = nav.modal() == Modal.EFFECTS;
        int index = nav.inspectionIndex();
        EffectSubject subject = subjects.get(nav.subjectIndex());
        List<StatusDetails> statuses = subject.effects();
        if (subject.team() != Team.PLAYER) reserved = 0;
        int count = effects ? statuses.size() : traits.size();
        float top = DETAIL_Y + DETAIL_H;
        float x = 2.02f, width = 4.84f, right = x + width + 0.18f;
        float rowH = 0.52f, stride = 0.65f;
        int rows = effects ? 4 : 5;
        int first = Math.clamp(index - 2, 0, Math.max(0, count - rows));
        glassPanel(dialogs, x, DETAIL_Y, width, DETAIL_H, 0f).setBackground(glossBg);
        placeLabel(dialogs, effects ? effectStyle : labelStyle, effects ? "ACTIVE EFFECTS" : "OPERATOR TRAITS",
            CYAN, x + 0.23f, top - 0.20f, Align.left);
        placeLabel(dialogs, effects ? effectStyle : tinyStyle, count == 0 ? "0" : (index + 1) + " / " + count,
            TEXT_DIM, x + width - 0.23f, top - 0.20f, Align.right);
        if (effects) subjectStrip(subjects, nav.subjectIndex(), x, top);
        for (int i = first; i < Math.min(first + rows, count); i++) {
            float y = top - (effects ? 1.47f : .68f) - (i - first) * stride - rowH;
            float left = x + 0.21f, w = width - 0.42f;
            rect(dialogs, left, y, w, rowH).fill(i == index ? CARD_HI : CARD).radius(CORNER_RADIUS);
            if (effects) {
                StatusDetails status = statuses.get(i);
                icon(dialogs, assets.statusIcon(status.type()), left + .08f, y + .05f, .42f, .42f, 1f);
                placeLabel(dialogs, effectStyle, status.name(), TEXT, left + .60f, y + .39f, Align.left);
                placeLabel(dialogs, effectStyle, status.summary(reserved), StagingHeader.effectColor(status.type()),
                    left + w - GAP, y + 0.39f, Align.right);
            } else {
                Trait trait = traits.get(i);
                icon(dialogs, trait.getIcon(), left + 0.09f, y + 0.04f, 0.44f, 0.44f, 1f);
                placeLabel(dialogs, tinyStyle, trait.getDisplayName(), TEXT, left + 0.66f, y + 0.39f, Align.left);
            }
            if (i == index) target(left, y, w, rowH);
        }
        Table info = glassPanel(dialogs, right, DETAIL_Y, WIDTH - x - right, DETAIL_H, 0.35f);
        info.setBackground(glossBg);
        info.top().left();
        if (effects) {
            Table identity = newTable();
            identity.add(label(effectStyle, subject.name(), teamColor(subject))).expandX().left();
            identity.add(label(effectStyle, subject.hp() + " / " + subject.maxHp() + " HP", TEXT)).right();
            info.add(identity).growX().row();
            info.add(divider()).growX().height(BORDER_THIN).padTop(.13f).padBottom(.18f).row();
        }
        if (count == 0) {
            info.add(label(effects ? effectStyle : statStyle, effects ? "No active effects" : "No traits yet", TEXT_DIM)).left().row();
        } else if (effects) {
            StatusDetails status = statuses.get(index);
            Color color = StagingHeader.effectColor(status.type());
            Table heading = newTable();
            heading.add(new Image(assets.statusIcon(status.type()))).size(.64f).padRight(.16f);
            Table captions = newTable();
            captions.add(label(effectTitleStyle, status.name(), color)).left().row();
            captions.add(label(effectStyle, status.reading(reserved), TEXT)).left().padTop(.05f).row();
            heading.add(captions).left();
            info.add(heading).left().row();
            info.add(divider()).growX().height(BORDER_THIN).padTop(0.20f).row();
            info.add(markupLabel(status.description(), effectMarkup)).growX().padTop(0.20f).row();
        } else {
            Trait trait = traits.get(index);
            info.add(label(titleStyle, trait.getDisplayName(), CYAN)).left().row();
            info.add(divider()).growX().height(BORDER_THIN).padTop(0.20f).row();
            info.add(markupLabel(Glossary.markup(trait.getDescription()), bodyMarkup)).growX().padTop(0.20f).row();
            for (Glossary.Term term : Glossary.inspect(trait.getDescription())) {
                info.add(markupLabel(Glossary.markup(term.name()) + "  " + term.definition(), tinyMarkup))
                    .growX().padTop(GAP).row();
            }
        }
    }

    private WorldTextLabel markupLabel(String markup, Font font) {
        WorldTextLabel l = new WorldTextLabel(markup, font, TEXT);
        l.setAlignment(Align.topLeft);
        return l;
    }

    private void updateCursor() {
        if (!cursorTargetSet) {
            cursorBezel.setVisible(false);
            cursorNeedsSnap = true;
            return;
        }
        cursorBezel.setVisible(true);
        float x = cursorTargetX - CURSOR_INSET, y = cursorTargetY - CURSOR_INSET;
        float w = cursorTargetW + 2 * CURSOR_INSET, h = cursorTargetH + 2 * CURSOR_INSET;
        boolean resized = !near(cursorDestW, w) || !near(cursorDestH, h);
        if (!cursorNeedsSnap && !resized && near(cursorDestX, x) && near(cursorDestY, y)) return;
        cursorBezel.clearActions();
        cursorBezel.getColor().a = 1f;
        float dx = x - cursorBezel.getX(), dy = y - cursorBezel.getY();
        if (cursorNeedsSnap || resized || dx * dx + dy * dy > 9f) {
            // Avoid sweeping a large rectangle across unrelated controls.
            cursorBezel.setBounds(x, y, w, h);
            cursorBezel.getColor().a = 0.55f;
            cursorBezel.addAction(Actions.fadeIn(0.085f, Interpolation.pow2Out));
        } else {
            cursorBezel.addAction(Actions.moveTo(x, y, CURSOR_GLIDE_DUR, Interpolation.pow3Out));
        }
        cursorNeedsSnap = false;
        cursorDestX = x; cursorDestY = y; cursorDestW = w; cursorDestH = h;
    }

    private void target(float x, float y, float w, float h) {
        cursorTargetX = x; cursorTargetY = y; cursorTargetW = w; cursorTargetH = h;
        cursorTargetSet = true;
    }

    // ── menu particles ──────────────────────────────────────────────────────
    /** Chill teal→purple send-off over each filled slot; play before the exit fade. */
    public void confirmFlourish(StagingSession session) {
        SlotKey[] keys = SlotKey.values();
        int n = keys.length;
        for (int i = 0; i < n; i++) {
            if (session.stack(keys[i]).isEmpty()) continue;
            Vfx.menuConfirmWisp().play(particles,
                    Anchor.at(StackLayout.x(i) + StackLayout.WIDTH / 2f, 0f, StackLayout.TOP - StackLayout.HEIGHT / 2f),
                    Drive.FULL, Channel.MENU);
        }
    }

    private void startAmbientMotes() {
        // Two soft bands: the left panel column and the tray strip.
        ambientLeft = Vfx.menuMotes().play(particles,
                Anchor.region(2.2f, 0f, 5.2f, 1.9f, 0f, 3.2f), Drive.FULL, Channel.MENU);
        ambientTray = Vfx.menuMotes().play(particles,
                Anchor.region(HandLayout.CENTER, 0f, 1.1f, 3.5f, 0f, 0.9f), Drive.FULL, Channel.MENU);
    }

    /** Restart the element motes over the portrait whenever the highlighted card changes. */
    private void refreshDetailWisps(Skill highlighted) {
        if (highlighted == lastHighlighted) return;
        lastHighlighted = highlighted;
        if (detailWisps != null) { detailWisps.stop(); detailWisps = null; }
        if (highlighted == null) return;
        float imageW = DETAIL_IMAGE_HEIGHT;
        float imageCenterY = DETAIL_Y + DETAIL_H - 0.16f - DETAIL_IMAGE_HEIGHT / 2f;
        detailWisps = Vfx.menuElementWisps(highlighted.getElement()).play(particles,
                Anchor.region(DETAIL_X + PANEL_PAD + imageW / 2f, 0f, imageCenterY,
                              imageW * 0.4f, 0f, DETAIL_IMAGE_HEIGHT * 0.35f),
                Drive.FULL, Channel.MENU);
    }

    private void stopMenuEmitters() {
        if (ambientLeft != null)  { ambientLeft.stop();  ambientLeft = null; }
        if (ambientTray != null)  { ambientTray.stop();  ambientTray = null; }
        if (detailWisps != null)  { detailWisps.stop();  detailWisps = null; }
        lastHighlighted = null;
    }

    // ── actor builders ──────────────────────────────────────────────────────
    private Table glassPanel(Group parent, float x, float y, float w, float h, float pad) {
        Table panel = newTable();
        panel.setBackground(glassBg);
        panel.setBounds(x, y, w, h);
        panel.pad(pad);
        parent.addActor(panel);
        return panel;
    }

    private void cornerBrackets(float x, float y, float w, float h) {
        float arm = 0.4f, t = BORDER_HEAVY;
        rect(detail, x, y + h - t, arm, t).fill(CYAN);
        rect(detail, x, y + h - arm, t, arm).fill(CYAN);
        rect(detail, x + w - arm, y, arm, t).fill(CYAN);
        rect(detail, x + w - t, y, t, arm).fill(CYAN);
    }

    private Bezel rect(Group g, float x, float y, float w, float h) {
        Bezel b = new Bezel(roundedRect);
        b.setBounds(x, y, w, h);
        g.addActor(b);
        return b;
    }

    private Image divider() {
        Image line = new Image(pixel);
        line.setColor(OUTLINE_V);
        return line;
    }

    private void icon(Group g, Texture tex, float x, float y, float w, float h, float alpha) {
        Image im = new Image(tex);
        im.setBounds(x, y, w, h);
        im.getColor().a = alpha;
        g.addActor(im);
    }

    private Label label(Label.LabelStyle style, String text, Color c) {
        Label l = new Label(text, style);
        l.setColor(c);
        return l;
    }

    /** Hand-placed label; {@code yTop} is the text's top edge, {@code x} honors {@code align}. */
    private Label placeLabel(Group g, Label.LabelStyle style, String text, Color c,
                             float x, float yTop, int align) {
        Label l = label(style, text, c);
        l.pack();
        float lx = align == Align.right ? x - l.getWidth()
                 : align == Align.center ? x - l.getWidth() / 2f : x;
        l.setPosition(lx, yTop - l.getHeight());
        g.addActor(l);
        return l;
    }

    public void dispose() {
        stage.dispose();
        artwork.dispose();
        roundedRect.dispose();
        effectFont.dispose();
        effectTitleFont.dispose();
        titleFont.dispose(); bodyFont.dispose(); statFont.dispose(); labelFont.dispose(); tinyFont.dispose();
    }

    /** Cooldowns count staging turns, not seconds. */
    private static String turns(Skill s) {
        int n = s.getCooldownTurns();
        return n + (n == 1 ? " TURN" : " TURNS");
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) < 0.001f; }
    private static Color withA(Color c, float a) { return new Color(c.r, c.g, c.b, a); }

    /** Draws the menu particle engine; sits between the panels and the cursor. */
    private final class ParticleLayer extends Actor {
        @Override
        public void draw(Batch b, float parentAlpha) {
            for (Emitter e : particles.emitters()) e.render(particleCtx);
        }
    }
}
