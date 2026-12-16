package com.silverignis.ui.staging;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.silverignis.skills.Skill;

import java.util.IdentityHashMap;
import java.util.Map;

import static com.silverignis.ui.staging.HandLayout.*;
import static com.silverignis.ui.theme.UiTheme.*;

/** Clip in world units. The navigator retains focus, including during a scroll. */
public final class StagingHand extends Group {
    private final Group row = new Group();
    private final Label left, right, empty;
    private final Map<Skill, Float> previousX = new IdentityHashMap<>();
    private HandLayout layout = new HandLayout(0, 0);
    private int selected = -1;
    private boolean trackReflow;


    public StagingHand(Label.LabelStyle style) {
        Group window = new Group() {
            @Override
            protected void drawChildren(Batch batch, float alpha) {
                batch.flush();
                if (clipBegin(MARGIN, 0, 2 * (CENTER - MARGIN), StagingLayout.DETAIL_Y)) {
                    super.drawChildren(batch, alpha);
                    batch.flush();
                    clipEnd();
                }
            }
        };
        addActor(window);
        window.addActor(row);
        left = caption(style, CYAN_HI);
        right = caption(style, CYAN_HI);
        empty = caption(style, TEXT_DIM);
        captionAt(empty, "HAND EMPTY", CENTER);
    }

    private Label caption(Label.LabelStyle style, Color color) {
        Label label = new Label("", style);
        label.setColor(color);
        addActor(label);
        return label;
    }

    private void captionAt(Label label, String text, float x) {
        label.setText(text);
        label.pack();
        label.setPosition(x - label.getWidth() / 2f, Y + (HEIGHT - label.getHeight()) / 2f);
    }

    public void reset(int size, int index, boolean opening) {
        previousX.clear();
        if (!opening) {
            for (int i = 0; i < row.getChildren().size; i++)
                previousX.put(card(i).skill(), row.getX() + card(i).getX());
        }
        row.clear();
        selected = -1;
        trackReflow = !opening;
        layout = HandLayout.follow(size, index, opening ? 0 : layout.first());
        row.setX(-layout.first() * STEP);
        empty.setVisible(size == 0);
        updateEdges();
    }

    public void addCard(StagingCard card) {
        int index = row.getChildren().size;
        float end = layout.x(index) - row.getX();
        float start = previousX.getOrDefault(card.skill(), layout.x(index)) - row.getX();
        if (index > 0) start = Math.max(start, card(index - 1).getX() + STEP);
        card.setY(Y);
        card.reflow(start, end);
        row.addActor(card);
    }

    private void updateEdges() {
        left.setVisible(layout.first() > 0);
        right.setVisible(layout.hiddenRight() > 0);
        captionAt(left, "< " + layout.first(), INDICATOR);
        captionAt(right, layout.hiddenRight() + " >", 2 * CENTER - INDICATOR);
    }

    public float focus(int index, boolean inHand) {
        int next = inHand && layout.size() > 0 ? index : -1;
        if (next < 0) trackReflow = false;
        if (next != selected) {
            if (selected >= 0) {
                card(selected).lift(false);
                trackReflow = false;
            }
            selected = next;
            if (next >= 0) {
                card(next).lift(true);
                HandLayout updated = HandLayout.follow(layout.size(), next, layout.first());
                if (layout.first() != updated.first()) {
                    layout = updated;
                    row.clearActions();
                    row.addAction(Actions.moveTo(-layout.first() * STEP, 0, 0.115f, Interpolation.pow3Out));
                    updateEdges();
                }
            }
        }
        return layout.x(index);
    }

    /** During an edit the selected face can still be sliding into its new cell. */
    public boolean tracking() { return trackReflow && selected >= 0; }
    public float selectedX() { return row.getX() + card(selected).getX(); }
    public float selectedY() { return card(selected).getY(); }

    void collect(StagingTransfers transfers) {
        for (int i = 0; i < row.getChildren().size; i++) transfers.hand(card(i));
    }

    public void reject(Skill skill) {
        for (int i = 0; i < row.getChildren().size; i++) {
            if (card(i).skill() == skill) {
                card(i).reject();
                return;
            }
        }
    }

    private StagingCard card(int index) { return (StagingCard) row.getChildren().get(index); }
}
