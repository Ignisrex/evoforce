package com.silverignis.ui.staging;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.silverignis.assets.GameAssets;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.silverignis.registry.Monster;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.systems.staging.StagingRules.Preview;
import com.silverignis.systems.staging.StagingSession;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;

import java.util.EnumMap;
import java.util.List;

import static com.silverignis.ui.theme.UiTheme.*;

/** A persistent strip. Only the mana forecast changes as the hand cursor moves. */
public final class StagingHeader extends Group {
    public static final float X = StagingLayout.EDGE, TOP = StagingLayout.HEADER_TOP,
        HEIGHT = StagingLayout.HEADER_HEIGHT, SIDE = StagingLayout.SIDE;
    private static final float CENTER = StagingLayout.WIDTH / 2 - X, BAR_WIDTH = 5.82f, BAR_HEIGHT = 0.21f;
    private final RoundedRectShader shader;
    private final Label traits, slots, mana, forecast, turn;
    private final Label[] effects = new Label[4];
    private final Image[] icons = new Image[effects.length];
    private final EnumMap<StatusType, TextureRegionDrawable> statusIcons = new EnumMap<>(StatusType.class);
    private final Group bar = new Group();
    private Bezel[] held = new Bezel[0], spent = new Bezel[0];
    private float cellWidth;
    private boolean showingDebt;
    private final ManaMotion motion = new ManaMotion();

    public StagingHeader(RoundedRectShader shader, Texture pixel, GameAssets assets, Monster species,
                         Label.LabelStyle title, Label.LabelStyle stat, Label.LabelStyle small, Label.LabelStyle effectStyle) {
        this.shader = shader;
        setBounds(X, TOP - HEIGHT, 2 * CENTER, HEIGHT);
        panel(0, SIDE);
        panel(SIDE + StagingLayout.GAP, 2 * (CENTER - SIDE - StagingLayout.GAP));
        panel(2 * CENTER - SIDE, SIDE);

        Image avatar = new Image(assets.avatar(species));
        avatar.setScaling(Scaling.fit);
        avatar.setBounds(0.04f, 0.03f, 1.29f, 1.29f);
        addActor(avatar);
        text(small, "OPERATOR", TEXT_DIM, 1.36f, 0.97f, 2.7f, Align.left);
        text(stat, species.name().replace('_', ' '), CYAN_HI, 1.36f, 0.60f, 2.7f, Align.left);
        traits = text(small, "", TEXT, 1.36f, 0.17f, 2.7f, Align.left);

        mana = text(title, "", CYAN_HI, CENTER - 2.5f, 0.87f, 5f, Align.center);
        turn = text(effectStyle, "", TEXT, CENTER - BAR_WIDTH / 2f, .87f, 1.13f, Align.left);
        diamond(pixel, CENTER + 2.65f, 1.02f, 0.15f, CYAN_45);
        diamond(pixel, CENTER + 2.65f, 1.02f, 0.08f, CYAN_HI);
        diamond(pixel, CENTER + 2.88f, 1.02f, 0.052f, TEXT_DIM);
        bar.setPosition(CENTER - BAR_WIDTH / 2f, 0.53f);
        addActor(bar);
        slots = text(small, "", TEXT_DIM, CENTER - BAR_WIDTH / 2f, 0.13f, 1.65f, Align.left);
        forecast = text(small, "", TEXT, CENTER - 1.2f, 0.13f, 4.11f, Align.right);

        float start = 2 * CENTER - SIDE + 0.19f;
        text(small, "ACTIVE EFFECTS  >", CYAN, start, 0.94f, 3.8f, Align.left);
        for (StatusType type : StatusType.values())
            statusIcons.put(type, new TextureRegionDrawable(assets.statusIcon(type)));
        for (int i = 0; i < effects.length; i++) {
            float x = start + i % 2 * 1.97f, y = .53f - i / 2 * .38f;
            icons[i] = new Image();
            icons[i].setBounds(x, y - .02f, .34f, .34f);
            addActor(icons[i]);
            effects[i] = text(effectStyle, "", TEXT, x + .41f, y, 1.45f, Align.left);
        }
    }

    private void panel(float x, float width) {
        Bezel panel = new Bezel(shader).fill(PANEL).radius(CORNER_RADIUS)
            .border(CYAN_45, BORDER).glow(withA(CYAN, 0.08f), 0.08f);
        panel.setBounds(x, 0, width, HEIGHT);
        addActor(panel);
    }

    private void diamond(Texture pixel, float x, float y, float size, Color color) {
        Image gem = new Image(pixel);
        gem.setBounds(x - size / 2f, y - size / 2f, size, size);
        gem.setOrigin(Align.center);
        gem.setRotation(45f);
        gem.setColor(color);
        addActor(gem);
    }

    private Label text(Label.LabelStyle style, String value, Color color, float x, float y, float w, int align) {
        Label label = new Label(value, style);
        label.setBounds(x, y, w, 0.30f);
        label.setAlignment(align);
        label.setColor(color);
        addActor(label);
        return label;
    }

    public void showTurn(int number) {
        turn.setText("TURN " + number);
    }

    public void refreshDraft(StagingSession session, int traitCount, List<StatusDetails> active) {
        traits.setText("TRAITS  " + traitCount + "  >");
        slots.setText("SLOTS " + session.used() + "/" + session.capacity());
        if (held.length != session.maxMana()) buildBar(session.maxMana());
        for (int i = 0; i < effects.length; i++) {
            Label label = effects[i];
            float scale = label.getStyle().font.getScaleX();
            label.setFontScale(scale);
            label.setColor(TEXT_DIM);
            icons[i].setVisible(false);
            label.setX(icons[i].getX());
            if (i >= active.size()) label.setText(i == 0 ? "None" : "");
            else if (i == effects.length - 1 && active.size() > effects.length)
                label.setText("+" + (active.size() - i) + " more");
            else {
                StatusDetails status = active.get(i);
                StatusType type = status.type();
                icons[i].setDrawable(statusIcons.get(type));
                icons[i].setVisible(true);
                label.setX(icons[i].getX() + .41f);
                label.setText(status.summary(session.reservedChill()));
                label.setColor(effectColor(type));
                if (label.getPrefWidth() > label.getWidth()) label.setFontScale(scale * label.getWidth() / label.getPrefWidth());
            }
        }
    }

    public static Color effectColor(StatusType type) {
        return type == StatusType.CHILL ? CYAN_HI : type.isBeneficial() ? RECOVERY : CRITICAL;
    }

    private void buildBar(int capacity) {
        bar.clearChildren();
        held = new Bezel[capacity];
        spent = new Bezel[capacity];
        float step = BAR_WIDTH / capacity;
        cellWidth = step * 0.91f;
        for (int i = 0; i < capacity; i++) {
            float x = step * i + (step - cellWidth) / 2f;
            segment(x, cellWidth, SURF_LOW).border(OUTLINE_V, BORDER_THIN);
            spent[i] = segment(x, 0, MANA);
            held[i] = segment(x, 0, CYAN);
        }
    }

    private Bezel segment(float x, float w, Color color) {
        Bezel segment = new Bezel(shader).radius(0.035f).fill(color);
        segment.setBounds(x, 0, w, BAR_HEIGHT);
        bar.addActor(segment);
        return segment;
    }

    public void preview(StagingSession session, Preview price, boolean snap) {
        StagingBudget budget = StagingBudget.project(session.available(), session.projectedDebt(), price);
        mana.setText(budget.debt() > 0 ? "0 MP   /   DEBT " + StagingBudget.debtText(budget.debt())
            : "MANA   " + StagingBudget.manaText(budget.available()) + " / " + session.maxMana());
        mana.setColor(budget.debt() > 0 ? DEBT : CYAN_HI);
        forecast.setText(budget.hint());
        forecast.setColor(price == null ? TEXT_DIM : !price.allowed() ? WARNING
            : price.projectedDebt() > budget.debt() ? DEBT : price.cost() == 0 ? RECOVERY : TEXT);
        boolean debt = budget.debt() > 0;
        for (Bezel cell : spent) cell.fill(debt ? DEBT : MANA);
        motion.target(debt ? budget.debt() : budget.available(), debt ? 0 : budget.after(),
            snap || debt != showingDebt);
        showingDebt = debt;
        drawBalance();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (motion.advance(delta)) drawBalance();
    }

    private void drawBalance() {
        for (int i = 0; i < held.length; i++) {
            spent[i].setWidth(cellWidth * Math.clamp(motion.available() - i, 0f, 1f));
            held[i].setWidth(cellWidth * Math.clamp(motion.after() - i, 0f, 1f));
        }
    }
}
