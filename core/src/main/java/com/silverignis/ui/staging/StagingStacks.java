package com.silverignis.ui.staging;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Align;
import com.silverignis.input.InputPrompts;
import com.silverignis.skills.Skill;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.systems.staging.StagingSession;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.silverignis.ui.staging.StackLayout.*;
import static com.silverignis.ui.staging.StagingLayout.BODY_TOP;
import static com.silverignis.ui.staging.StagingLayout.COLUMN;
import static com.silverignis.ui.staging.StagingLayout.STACK_X;
import static com.silverignis.ui.staging.StagingLayout.STACK_W;
import static com.silverignis.ui.theme.UiTheme.*;

/** One persistent column per binding. Focus swaps the full face and title strip in place. */
public final class StagingStacks extends Group {
    private final RoundedRectShader shader;
    private final CardArtwork artwork;
    private final Texture pixel;
    private final Label.LabelStyle font;
    private final InputPrompts prompts;
    private final List<Column> columns = new ArrayList<>();

    public StagingStacks(RoundedRectShader shader, Texture pixel, Label.LabelStyle font, InputPrompts prompts,
                         CardArtwork artwork) {
        this.artwork = artwork;
        this.shader = shader;
        this.pixel = pixel;
        this.font = font;
        this.prompts = prompts;
        float bottom = StagingLayout.DETAIL_Y;
        Bezel frame = panel(this, BODY_TOP - bottom, CYAN_45, PANEL);
        frame.setBounds(STACK_X, bottom, STACK_W, BODY_TOP - bottom);
        float center = STACK_X + STACK_W / 2;
        caption(this, "EXECUTION STACKS", CYAN_HI, STACK_X, BODY_TOP - 0.38f, STACK_W, 0.34f);
        for (int side : new int[]{-1, 1}) {
            line(this, center + side * 2.31f, BODY_TOP - 0.21f, 2.19f, BORDER_THIN, CYAN_45);
            line(this, center + side * 1.16f, BODY_TOP - 0.21f, 0.08f, 0.08f, CYAN_HI).setRotation(45);
            line(this, center + side * COLUMN / 2, (TOP + bottom) / 2, BORDER_THIN, TOP - bottom - 0.2f, OUTLINE_V);
        }
        for (SlotKey key : SlotKey.values()) {
            Column column = new Column(key);
            columns.add(column);
            addActor(column);
        }
    }

    public void refresh(StagingSession session, boolean opening) {
        for (Column column : columns) column.bind(session.stack(column.key), opening);
    }

    public float focus(StagingNavigator nav) {
        boolean inspecting = nav.zone() == StagingNavigator.Zone.STACKS;
        int depth = inspecting ? nav.depth() : 0;
        for (Column column : columns) column.expand(inspecting && column.key == nav.slot() ? depth : 0);
        Column current = columns.get(nav.slotIndex());
        return current.layout.y(depth);
    }

    void collect(StagingTransfers transfers) {
        for (Column column : columns) {
            for (int i = 0; i < column.cards.size(); i++) {
                transfers.stack(column.cards.get(i), column.strips.get(i));
            }
        }
    }

    private Image line(Group parent, float x, float y, float w, float h, Color color) {
        Image bar = new Image(pixel);
        bar.setBounds(x - w / 2, y - h / 2, w, h);
        bar.setOrigin(Align.center);
        bar.setColor(color);
        parent.addActor(bar);
        return bar;
    }

    private final class Column extends Group {
        final SlotKey key;
        final Label binding;
        final Group body = new Group();
        final List<StagingCard> cards = new ArrayList<>();
        final List<Group> strips = new ArrayList<>();
        List<Skill> skills = List.of();
        StackLayout layout;
        static final float DURATION = 0.11f;
        float elapsed;
        float[] start, weights;

        Column(SlotKey key) {
            this.key = key;
            setX(StackLayout.x(key.ordinal()));
            Bezel socket = panel(this, 0.32f, CYAN_45, SURF_LOW);
            socket.setBounds(WIDTH / 2 - 0.32f, TOP + 0.08f, 0.64f, 0.32f);
            for (int side : new int[]{-1, 1})
                line(this, WIDTH / 2 + side * 0.53f, TOP + 0.24f, 0.32f, BORDER_THIN, CYAN_45);
            binding = caption(this, "", CYAN_HI, 0, TOP + 0.08f, WIDTH, 0.32f);
            addActor(body);
        }

        void bind(List<Skill> next, boolean opening) {
            binding.setText(prompts.slot(key));
            if (!opening && next.equals(skills)) return;
            skills = next;
            layout = null;
            start = new float[next.size()];
            weights = new float[next.size()];
            body.clear();
            body.setY(0);
            body.getColor().a = 1;
            cards.clear();
            strips.clear();
            if (skills.isEmpty()) {
                panel(body, HEIGHT, OUTLINE_V, SURF_LOW).setY(TOP - HEIGHT);
                line(body, WIDTH / 2, TOP - HEIGHT / 2, 0.46f, 0.46f, OUTLINE_V).setRotation(45);
                line(body, WIDTH / 2, TOP - HEIGHT / 2, 0.42f, 0.42f, SURF_LOW).setRotation(45);
                caption(body, "+", OUTLINE, 0, TOP - HEIGHT, WIDTH, HEIGHT);
            }
            float step = new StackLayout(skills.size(), 0).step();
            for (Skill skill : skills) {
                StagingCard card = new StagingCard(skill, null, artwork, font, null);
                card.setScale(SCALE);
                cards.add(card);
                body.addActor(card);
                Group strip = new Group();
                strip.setSize(WIDTH, step);
                Color tint = StagingCard.elementColor(skill.getElement());
                panel(strip, step - 0.018f, withA(tint, 0.55f), GLOSS);
                caption(strip, skill.getDisplayName().toUpperCase(Locale.ROOT), TEXT,
                    0.06f, 0, WIDTH - 0.12f, step - 0.018f);
                strips.add(strip);
                body.addActor(strip);
            }
            if (opening) {
                body.getColor().a = 0;
                body.setY(-0.24f);
                body.addAction(Actions.sequence(Actions.delay(0.05f * key.ordinal()),
                    Actions.parallel(Actions.fadeIn(0.22f), Actions.moveTo(0, 0, 0.24f, Interpolation.pow2Out))));
            }
        }

        void expand(int index) {
            if (layout != null && layout.expanded() == index) return;
            elapsed = layout == null ? DURATION : 0;
            System.arraycopy(weights, 0, start, 0, weights.length);
            layout = new StackLayout(skills.size(), index);
            arrange();
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            if (layout == null || elapsed >= DURATION) return;
            elapsed = Math.min(DURATION, elapsed + delta);
            arrange();
        }

        // Interpolate row heights together so the column stays anchored even on reversal.
        private void arrange() {
            float progress = Interpolation.smooth.apply(elapsed / DURATION);
            float top = TOP;
            for (int i = 0; i < cards.size(); i++) {
                float target = layout.expanded() == i ? 1 : 0;
                float weight = weights[i] = start[i] + (target - start[i]) * progress;
                float height = layout.step() + (HEIGHT - layout.step()) * weight;
                StagingCard card = cards.get(i);
                Group strip = strips.get(i);
                card.setVisible(weight > 0);
                card.setY(top - HEIGHT);
                card.reveal(weight >= 1 ? HandLayout.HEIGHT : height / SCALE);
                top -= height;
                strip.setVisible(weight < 0.5f);
                strip.setY(top);
            }
        }
    }

    private Bezel panel(Group parent, float height, Color edge, Color fill) {
        Bezel panel = new Bezel(shader).fill(fill).border(edge, BORDER).radius(CORNER_RADIUS);
        panel.setBounds(0, 0, WIDTH, height);
        parent.addActor(panel);
        return panel;
    }

    private Label caption(Group parent, String text, Color color, float x, float y, float width, float height) {
        Label label = new Label(text, font);
        label.setColor(color);
        label.setAlignment(Align.center);
        label.setBounds(x, y, width, height);
        float scale = Math.min(width / Math.max(width, label.getPrefWidth()), height / Math.max(height, label.getPrefHeight()));
        if (scale < 1) label.setFontScale(font.font.getScaleX() * scale);
        parent.addActor(label);
        return label;
    }
}
