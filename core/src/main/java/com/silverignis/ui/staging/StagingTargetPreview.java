package com.silverignis.ui.staging;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.silverignis.components.Direction;
import com.silverignis.entities.Battlefield;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillTargeting;
import com.silverignis.skills.SkillTargeting.*;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;

import static com.silverignis.ui.staging.StagingLayout.*;
import static com.silverignis.ui.theme.UiTheme.*;

/** A fixed example, independent of the encounter, current mana and enemy occupancy. */
public final class StagingTargetPreview extends Group {
    private static final int COL = Battlefield.COLS / 2 - 2, ROW = Battlefield.ROWS / 2;
    private static final float H = 2.66f, STEP = 0.325f, CELL = STEP - 0.0375f;
    private static final float CENTER = PREVIEW_W / 2;
    private static final Color HOME = rgb(0x25, 0x39, 0x50), AWAY = rgb(0x47, 0x2b, 0x36);
    private static final Direction[] RAYS = Direction.values();
    private final Texture pixel;
    private final Label caption;
    private final Color wash = new Color();
    private Skill selected;
    private boolean cultivated;
    private Pattern pattern;
    private Color tint;
    private float age;

    public StagingTargetPreview(RoundedRectShader shader, Texture pixel, Label.LabelStyle font) {
        this.pixel = pixel;
        setBounds(PREVIEW_X, BODY_TOP - H, PREVIEW_W, H);
        Bezel panel = new Bezel(shader).fill(GLOSS).border(CYAN_45, BORDER).radius(CORNER_RADIUS);
        panel.setSize(PREVIEW_W, H);
        addActor(panel);
        label(font, "TARGET PATTERN", CYAN_HI, H - 0.44f);
        caption = label(font, "", TEXT, 0.10f);
        setVisible(false);
    }

    private Label label(Label.LabelStyle font, String text, Color color, float y) {
        Label label = new Label(text, font);
        label.setColor(color);
        label.setAlignment(Align.center);
        label.setBounds(0, y, PREVIEW_W, 0.34f);
        addActor(label);
        return label;
    }

    public void show(Skill skill, boolean cultivated) {
        if (selected == skill && this.cultivated == cultivated) return;
        this.cultivated = cultivated;
        selected = skill;
        setVisible(skill != null);
        age = 0;
        if (skill == null) return;
        pattern = skill.getShape() == Skill.Shape.STRIKE
            ? SkillTargeting.strike(skill.getShapeConfig(), COL, ROW, 1, cultivated, c -> false)
            : SkillTargeting.resolve(skill, COL, ROW, 1);
        tint = StagingCard.elementColor(skill.getElement());
        wash.set(GLOSS).lerp(tint, 0.41f);
        caption.setText(switch (pattern) {
            case Beam b -> "Entire row ahead";
            case Lane lane -> lane.rowSpan() == 1 ? "First impact" : lane.rowSpan() + " rows / first impact";
            case StrikeGeometry s -> "Dash up to " + (s.dashCol() - COL) + " / strike " + s.hitTiles();
            case Landing l -> "Lob " + (l.col() - COL) + " tiles ahead";
            case Zone z -> z.pull() ? "Pull toward zone" : "Place zone ahead";
            case Self self -> "Self";
        });
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (isVisible()) age = (age + delta) % 2.2f;
    }

    private static float x(int col) { return CENTER + (col - (Battlefield.COLS - 1) / 2f) * STEP; }
    private static float y(int row) { return H / 2 + (row - (Battlefield.ROWS - 1) / 2f) * STEP; }

    @Override
    protected void drawChildren(Batch batch, float parentAlpha) {
        super.drawChildren(batch, parentAlpha);
        if (pattern == null) return;
        float alpha = parentAlpha * getColor().a;
        for (int c = 0; c < Battlefield.COLS; c++) {
            color(batch, c < Battlefield.COLS / 2 ? HOME : AWAY, alpha);
            for (int r = 0; r < Battlefield.ROWS; r++) square(batch, x(c), y(r), CELL);
        }
        color(batch, OUTLINE, alpha);
        batch.draw(pixel, CENTER - 0.007f, y(0) - STEP / 2, 0.014f, STEP * Battlefield.ROWS);

        // The static path is complete from frame one. The moving cue waits for browsing to settle.
        float t = MathUtils.clamp((age - 0.14f) / 0.55f, 0, 1);
        float pulse = MathUtils.sin(t * MathUtils.PI);
        float start = x(COL), base = y(ROW);
        switch (pattern) {
            case Beam b -> {
                for (int c = b.firstCol(); c <= b.lastCol(); c++) tile(batch, c, b.row(), alpha);
                color(batch, tint, alpha);
                batch.draw(pixel, start, base - 0.015f, x(b.lastCol()) - start + CELL / 2, 0.03f);
                spark(batch, MathUtils.lerp(start, x(b.lastCol()), t), base, pulse, alpha);
            }
            case Lane lane -> {
                for (int row = lane.firstRow(); row < lane.firstRow() + lane.rowSpan(); row++) {
                    color(batch, tint, alpha);
                    for (int c = lane.firstCol(); c <= lane.lastCol(); c++) {
                        batch.draw(pixel, x(c) - 0.12f, y(row) - 0.014f, 0.16f, 0.028f);
                        arrow(batch, x(c) + 0.09f, y(row), 1, 0);
                    }
                    spark(batch, MathUtils.lerp(x(lane.firstCol()), x(lane.lastCol()), t), y(row), pulse, alpha);
                }
            }
            case StrikeGeometry s -> {
                color(batch, CYAN_HI, alpha);
                for (int c = COL + 1; c <= s.dashCol(); c++) arrow(batch, x(c) + 0.05f, base, 1, 0);
                for (int i = 0; i < s.hitTiles(); i++) {
                    tile(batch, s.hitCol(i), s.row(), alpha);
                    spark(batch, x(s.hitCol(i)), base, Math.max(0, -MathUtils.sin(t * 2 * MathUtils.PI)), alpha);
                }
                spark(batch, MathUtils.lerp(start, x(s.dashCol()), Math.min(1, t * 2)), base, pulse, alpha);
            }
            case Landing l -> {
                tile(batch, l.col(), l.row(), alpha);
                color(batch, tint, alpha);
                for (int i = 1; i < 10; i++) {
                    float u = i / 10f;
                    square(batch, MathUtils.lerp(start, x(l.col()), u), base + arc(u), 0.036f);
                }
                spark(batch, MathUtils.lerp(start, x(l.col()), t), base + arc(t), pulse, alpha);
            }
            case Zone z -> {
                tile(batch, z.col(), z.row(), alpha);
                color(batch, tint, alpha);
                diamond(batch, x(z.col()), y(z.row()), 0.10f + 0.055f * pulse);
                if (z.pull()) pull(batch, z, t);
            }
            case Self self -> tile(batch, self.col(), self.row(), alpha);
        }
        color(batch, CYAN_HI, alpha);
        diamond(batch, start, base, 0.165f + (pattern instanceof Self ? 0.04f * pulse : 0));
        color(batch, SURF_LOW, alpha);
        diamond(batch, start, base, 0.095f);
        color(batch, TEXT, alpha);
        square(batch, start, base, 0.048f);
        batch.setColor(Color.WHITE);
    }

    private static float arc(float t) { return 1.4f * t * (1 - t); }

    private void pull(Batch batch, Zone zone, float t) {
        for (Direction d : RAYS) {
            for (int c = zone.col() + d.dCol, r = zone.row() + d.dRow;
                 c >= 0 && c < Battlefield.COLS && r >= 0 && r < Battlefield.ROWS;
                 c += d.dCol, r += d.dRow) {
                if (c == COL && r == ROW) break;
                float shift = 0.04f + t * 0.06f;
                arrow(batch, x(c) - d.dCol * shift, y(r) - d.dRow * shift, -d.dCol, -d.dRow);
            }
        }
    }

    private void tile(Batch batch, int col, int row, float alpha) {
        if (col < 0 || col >= Battlefield.COLS || row < 0 || row >= Battlefield.ROWS) return;
        color(batch, tint, alpha);
        square(batch, x(col), y(row), CELL);
        color(batch, wash, alpha);
        square(batch, x(col), y(row), CELL - 0.045f);
    }

    private void arrow(Batch batch, float x, float y, int dx, int dy) {
        for (int i = 0; i < 4; i++) {
            float step = 0.023f * i;
            square(batch, x - (dx + dy) * step, y - (dy - dx) * step, 0.038f);
            square(batch, x - (dx - dy) * step, y - (dy + dx) * step, 0.038f);
        }
    }

    private void spark(Batch batch, float x, float y, float pulse, float alpha) {
        if (pulse <= 0) return;
        color(batch, Color.WHITE, pulse * alpha);
        diamond(batch, x, y, 0.105f);
    }

    private static void color(Batch batch, Color color, float alpha) {
        batch.setColor(color.r, color.g, color.b, color.a * alpha);
    }

    private void square(Batch batch, float x, float y, float size) {
        batch.draw(pixel, x - size / 2, y - size / 2, size, size);
    }

    private void diamond(Batch batch, float x, float y, float size) {
        float h = size / 2;
        batch.draw(pixel, x - h, y - h, h, h, size, size, 1, 1, 45, 0, 0, 1, 1, false, false);
    }
}
