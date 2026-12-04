package com.silverignis.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.silverignis.components.Team;
import com.silverignis.particles.Anchor;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.SceneRenderable;
import com.silverignis.systems.combat.Combatant;

/** The guard barrier curving round a combatant's front. Visual only: it reads the guard, never changes it. */
public final class GuardFx implements SceneRenderable {

    private static final float FORM_TIME = 3f / 60f;
    private static final float DISSOLVE_TIME = 2f / 60f;
    private static final float BLOCK_TIME = 0.25f;
    private static final float PARRY_TIME = 0.4f;

    // An arc around the owner's front: radius in tiles, band height in panel widths.
    private static final float RADIUS_COLS = 0.62f;
    private static final float RADIUS_ROWS = 0.62f;
    private static final float HALF_ARC = 72f * MathUtils.degreesToRadians;
    private static final float LIFT = 0.12f;
    private static final float BAND = 0.62f;
    private static final int SEGMENTS = 12;

    private final Combatant owner;
    private float level;
    private float block = 1f;
    private float parry = 1f;
    private boolean wasUp;

    private final Vector2 near = new Vector2();
    private final Vector2 far = new Vector2();
    private final float[] verts = new float[20];

    public GuardFx(Combatant owner) { this.owner = owner; }

    public void blocked() { block = 0f; }
    public void parried() { parry = 0f; }

    /** Returns true on the frame the guard went up. */
    public boolean update(float delta) {
        boolean up = owner.getActionController().isGuarding();
        boolean raised = up && !wasUp;
        wasUp = up;
        level = up ? Math.min(1f, level + delta / FORM_TIME) : Math.max(0f, level - delta / DISSOLVE_TIME);
        block = Math.min(1f, block + delta / BLOCK_TIME);
        parry = Math.min(1f, parry + delta / PARRY_TIME);
        return raised;
    }

    /** Where the barrier's middle stands on the floor, for effects that gather on it. */
    public Anchor anchor() {
        float dir = owner.getTeam() == Team.PLAYER ? 1f : -1f;
        return Anchor.at(Battlefield.floorX(owner.getCol() + dir * RADIUS_COLS), 0.45f, Battlefield.floorZ(owner.getRow()));
    }

    @Override public float depth() { return Battlefield.floorZ(owner.getVisualRow()) + 0.01f; }
    @Override public RenderLayer layer() { return RenderLayer.BILLBOARD; }

    @Override
    public void render(RenderContext rc) {
        if (level <= 0f) return;

        float dir = owner.getTeam() == Team.PLAYER ? 1f : -1f;
        float col = owner.getVisualCol(rc.lag());
        float row = owner.getVisualRow(rc.lag());

        ShaderProgram p = rc.skillShaders.begin(rc.batch, "guard");
        p.setUniformf("u_form", level);
        p.setUniformf("u_block", block);
        p.setUniformf("u_parry", parry);
        float white = Color.WHITE_FLOAT_BITS;
        float u0 = 0f, low0 = arcPoint(rc, col, row, dir, 0f, near), high0 = low0 + bandHeight;
        for (int i = 1; i <= SEGMENTS; i++) {
            float u1 = i / (float) SEGMENTS;
            float low1 = arcPoint(rc, col, row, dir, u1, far), high1 = low1 + bandHeight;
            put(0, near.x, low0, white, u0, 0f);
            put(1, near.x, high0, white, u0, 1f);
            put(2, far.x, high1, white, u1, 1f);
            put(3, far.x, low1, white, u1, 0f);
            rc.skillShaders.quad(rc.batch, verts);
            near.set(far);
            u0 = u1; low0 = low1; high0 = high1;
        }
        rc.skillShaders.end(rc.batch);
    }

    private float bandHeight;

    /** Projects the arc's floor point at {@code u} (0 = camera side, 1 = far side) into {@code out}; returns the band's bottom y. */
    private float arcPoint(RenderContext rc, float col, float row, float dir, float u, Vector2 out) {
        float angle = (u * 2f - 1f) * HALF_ARC;
        float r = row + RADIUS_ROWS * MathUtils.sin(angle);
        rc.tileWorld(col + dir * RADIUS_COLS * MathUtils.cos(angle), r, out);
        float unit = rc.panelWidth() * rc.tileDepthScale(r);
        bandHeight = BAND * unit;
        return out.y + LIFT * unit;
    }

    private void put(int i, float x, float y, float color, float u, float v) {
        int o = i * 5;
        verts[o] = x;
        verts[o + 1] = y;
        verts[o + 2] = color;
        verts[o + 3] = u;
        verts[o + 4] = v;
    }
}
