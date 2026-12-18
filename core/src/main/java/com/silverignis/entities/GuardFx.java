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

/** A wraparound guard panel at the combatant's front. Visual only: it reads the guard, never changes it. */
public final class GuardFx implements SceneRenderable {

    private static final float FORM_TIME = 3f / 60f;
    private static final float DISSOLVE_TIME = 2f / 60f;
    private static final float BLOCK_TIME = 0.25f;
    private static final float PARRY_TIME = 0.4f;

    // An upright strip following the floor around the defender's front.
    private static final float RADIUS_COLS = 0.53f;
    private static final float RADIUS_ROWS = 0.48f;
    private static final float HALF_ARC = 72f * MathUtils.degreesToRadians;
    private static final float LIFT = 0.10f;
    private static final float BAND = 0.60f;
    private static final float CENTER_HEIGHT = LIFT + BAND * 0.5f;
    private static final int SEGMENTS = 32;
    private final Vector2 start = new Vector2();
    private final Vector2 end = new Vector2();

    private final Combatant owner;
    private float level;
    private float block = 1f;
    private float parry = 1f;
    private boolean wasUp;
    private int breaks;
    // Irregular glass cells in guard.frag surface coordinates, from camera side to far side.
    private static final float[] SITES = {
        -.56f, .09f, -.48f,-.11f, -.37f, .14f, -.31f,-.04f,
        -.22f,-.15f, -.16f, .08f, -.07f,-.06f, -.02f, .16f,
         .06f, .02f,  .12f,-.13f,  .19f, .12f,  .27f,-.04f,
         .35f,-.14f,  .40f, .09f,  .53f,-.05f,  .57f, .15f
    };
    private float breakCol, breakRow;
    private float shatter = 1f;
    private float pulseTime;
    private static final Color ICE = new Color(0.32f, 0.86f, 1f, 1f);

    public enum Change { NONE, RAISED, BROKEN }

    private final float[] verts = new float[20];

    public GuardFx(Combatant owner) {
        this.owner = owner;
        breaks = owner.getActionController().guardBreaks();
    }

    public void blocked() { block = 0f; }
    public void parried() { parry = 0f; }

    public Change update(float delta) {
        var guard = owner.getActionController();
        boolean up = guard.isGuarding();
        pulseTime = up ? pulseTime + delta : 0f;
        shatter = Math.min(1f, shatter + delta / 0.32f);
        boolean raised = up && !wasUp;
        wasUp = up;
        level = up ? Math.min(1f, level + delta / FORM_TIME) : Math.max(0f, level - delta / DISSOLVE_TIME);
        block = Math.min(1f, block + delta / BLOCK_TIME);
        parry = Math.min(1f, parry + delta / PARRY_TIME);
        if (breaks != guard.guardBreaks()) {
            breaks = guard.guardBreaks();
            breakCol = owner.getVisualCol();
            breakRow = owner.getVisualRow();
            shatter = 0f;
            level = 0f;
            return Change.BROKEN;
        }
        return raised ? Change.RAISED : Change.NONE;
    }

    /** Where the barrier's middle stands on the floor, for effects that gather on it. */
    public Anchor anchor() {
        float dir = owner.getTeam() == Team.PLAYER ? 1f : -1f;
        return Anchor.at(Battlefield.floorX(owner.getCol() + dir * RADIUS_COLS), CENTER_HEIGHT, Battlefield.floorZ(owner.getRow()));
    }

    @Override public float depth() { return Battlefield.floorZ(owner.getVisualRow()) + 0.01f; }
    @Override public RenderLayer layer() { return RenderLayer.BILLBOARD; }

    @Override
    public void render(RenderContext rc) {
        if (level <= 0f && shatter >= 1f && parry >= 1f) return;

        float dir = owner.getTeam() == Team.PLAYER ? 1f : -1f;
        float col = owner.getVisualCol(rc.lag());
        float row = owner.getVisualRow(rc.lag());

        if (shatter < 1f) drawBarrier(rc, breakCol, breakRow, dir, true);
        if (level > 0f) drawBarrier(rc, col, row, dir, false);
        if (parry >= 1f) return;
        float unit = rc.panelWidth() * rc.tileDepthScale(row);
        Vector2 center = rc.tileWorld(col + dir * RADIUS_COLS, row);
        float x = center.x, y = center.y + CENTER_HEIGHT * unit;
        // Contact effects finish independently of the guard button.
        rc.skillShaders.draw(rc.batch, "parry", x, y, 1.42f * unit, parry, dir, ICE);
    }

    private void drawBarrier(RenderContext rc, float col, float row, float dir, boolean broken) {
        ShaderProgram p = rc.skillShaders.begin(rc.batch, "guard");
        p.setUniformf("u_form", broken ? 1f : level);
        p.setUniformf("u_guard", broken ? 0f : owner.getActionController().guardRatio());
        p.setUniformf("u_pulse", 0.5f + 0.5f * MathUtils.sin(pulseTime * 15f));
        p.setUniformf("u_block", broken ? 1f : block);
        p.setUniformf("u_parry", broken ? 1f : parry);
        p.setUniformf("u_break", broken ? shatter : -1f);
        p.setUniform2fv("u_sites[0]", SITES, 0, SITES.length);
        if (!broken || shatter < .18f) drawSurface(rc, col, row, dir);
        if (broken) drawDust(rc, col, row, dir);
        rc.skillShaders.end(rc.batch);
    }

    // Release grains from the guard surface with a slight bias back toward the defender.
    private void drawDust(RenderContext rc, float col, float row, float dir) {
        for (int i = 0; i < SITES.length * 2; i++) {
            int site = (i / 4) * 2;
            float phase = i * 2.39996f;
            float seed = .5f + .5f * MathUtils.sin(i * 17.31f + .4f);
            float t = (shatter - .10f * seed) / (.55f + .35f * seed);
            if (t < 0f || t >= 1f) continue;
            float u = .5f + (SITES[site] + .062f * MathUtils.sin(phase)) / 1.44f;
            float top = projectEdge(rc, col, row, dir, u, start);
            float unit = (top - start.y) / BAND;
            float offset = SITES[site + 1] + .055f * MathUtils.cos(phase);
            float angle = i * 4.37f + seed * 2f;
            float travel = t * (2f - t);
            float scatter = .105f + .065f * MathUtils.sin(i * 7.13f);
            float x = start.x + dir * unit * travel * (scatter * MathUtils.cos(angle) - .055f);
            float y = start.y + unit * (BAND * .5f + offset + travel * scatter * MathUtils.sin(angle));
            float r = unit * (.014f + .006f * MathUtils.cos(i * 1.39f));
            // Red distinguishes dust from the white surface. Green carries age.
            float color = Color.toFloatBits(0f, t, 0f, 1f);
            put(0, x - r, y - r, color, 0f, 0f);
            put(1, x - r, y + r, color, 0f, 1f);
            put(2, x + r, y + r, color, 1f, 1f);
            put(3, x + r, y - r, color, 1f, 0f);
            rc.skillShaders.quad(rc.batch, verts);
        }
    }

    private void drawSurface(RenderContext rc, float col, float row, float dir) {
        float color = Color.WHITE_FLOAT_BITS;
        float top = projectEdge(rc, col, row, dir, 0f, start);
        for (int i = 1; i <= SEGMENTS; i++) {
            float u0 = (i - 1) / (float) SEGMENTS;
            float u1 = i / (float) SEGMENTS;
            float nextTop = projectEdge(rc, col, row, dir, u1, end);
            put(0, start.x, start.y, color, u0, 0f);
            put(1, start.x, top, color, u0, 1f);
            put(2, end.x, nextTop, color, u1, 1f);
            put(3, end.x, end.y, color, u1, 0f);
            rc.skillShaders.quad(rc.batch, verts);
            start.set(end);
            top = nextTop;
        }
    }

    // Store the bottom point and return the top at the same projected depth.
    private float projectEdge(RenderContext rc, float col, float row, float dir, float u, Vector2 bottom) {
        float angle = (2f * u - 1f) * HALF_ARC;
        float r = row + RADIUS_ROWS * MathUtils.sin(angle);
        rc.tileWorld(col + dir * RADIUS_COLS * MathUtils.cos(angle), r, bottom);
        float unit = rc.panelWidth() * rc.tileDepthScale(r);
        bottom.y += LIFT * unit;
        return bottom.y + BAND * unit;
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
