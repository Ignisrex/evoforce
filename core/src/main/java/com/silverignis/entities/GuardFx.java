package com.silverignis.entities;

import com.badlogic.gdx.math.Matrix4;
import com.silverignis.components.Team;
import com.silverignis.particles.Anchor;
import com.silverignis.render.*;
import com.silverignis.render.WorldRenderer.WorldMesh;
import com.silverignis.systems.combat.Combatant;

import static com.silverignis.render.GuardGeometry.CENTER_HEIGHT;
import static com.silverignis.render.GuardGeometry.RADIUS_COLS;

/** A wraparound guard panel at the combatant's front. Visual only: it reads the guard, never changes it. */
public final class GuardFx {

    private static final float FORM_TIME = 3f / 60f;
    private static final float DISSOLVE_TIME = 2f / 60f;
    private static final float BLOCK_TIME = 0.25f;
    private static final float PARRY_TIME = 0.4f;

    private final Matrix4 surface = new Matrix4(), fragments = new Matrix4(), flash = new Matrix4();
    private WorldMesh glass, shards, reversal;
    private final float dir;
    private final Combatant owner;
    private float level;
    private float block = 1f;
    private float parry = 1f;
    private boolean wasUp;
    private int breaks;
    private float breakCol, breakRow;
    private float shatter = 1f;
    private float pulseTime;

    public enum Change { NONE, RAISED, BROKEN }

    public GuardFx(Combatant owner) {
        this.owner = owner;
        dir = owner.getTeam() == Team.PLAYER ? 1f : -1f;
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
        return Anchor.at(Battlefield.floorX(owner.getCol() + dir * RADIUS_COLS), CENTER_HEIGHT, Battlefield.floorZ(owner.getRow()));
    }

    public void submit(WorldRenderer renderer, RenderContext rc) {
        if (level <= 0 && shatter >= 1 && parry >= 1) return;
        if (glass == null) {
            SkillShaders resources = rc.skillShaders;
            glass = barrier(resources, surface, false);
            shards = barrier(resources, fragments, true);
            reversal = new WorldMesh(resources.effectPlane(), new MeshMaterial(resources.parry(),
                MeshState.TRANSLUCENT, shader -> shader.setUniformf("u_time", parry)), flash);
        }
        if (shatter < 1) {
            place(fragments, breakCol, breakRow);
            renderer.submit(shards);
        }
        float col = owner.getVisualCol(rc.lag());
        float row = owner.getVisualRow(rc.lag());
        if (level > 0) {
            place(surface, col, row);
            renderer.submit(glass);
        }
        if (parry < 1) {
            float size = Battlefield.panelFloorWidth() * 1.42f;
            flash.setToTranslation(Battlefield.floorX(col + dir * RADIUS_COLS), CENTER_HEIGHT,
                Battlefield.floorZ(row) + .04f).scale(size, size * .5f, 1).translate(-.5f, 0, 0);
            renderer.submit(reversal);
        }
    }

    private void place(Matrix4 world, float col, float row) {
        world.setToTranslation(Battlefield.floorX(col), 0, Battlefield.floorZ(row)).scale(dir, 1, 1);
    }

    private WorldMesh barrier(SkillShaders resources, Matrix4 world, boolean broken) {
        return new WorldMesh(resources.barrier(), new MeshMaterial(resources.glass(), MeshState.TRANSLUCENT, p -> {
            p.setUniformf("u_form", broken ? 1f : level);
            p.setUniformf("u_guard", broken ? 0f : owner.getActionController().guardRatio());
            p.setUniformf("u_time", pulseTime);
            p.setUniformf("u_block", broken ? 1f : block);
            p.setUniformf("u_parry", broken ? 1f : parry);
            p.setUniformf("u_break", broken ? shatter : -1f);
        }), world);
    }
}
