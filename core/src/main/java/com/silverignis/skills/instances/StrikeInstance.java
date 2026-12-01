package com.silverignis.skills.instances;

import com.silverignis.components.Action;
import com.silverignis.entities.Battlefield;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.SkillInstance;
import com.silverignis.skills.StrikeConfig;
import com.silverignis.systems.combat.Combatant;

import java.util.HashSet;
import java.util.Set;

public class StrikeInstance extends SkillInstance {

    private final int dir;
    private final int strikeFromCol;
    private final int firstTargetCol;
    private final int hitTiles;
    private final int row;

    private boolean dashed = false;
    private boolean home = false;
    private final Set<Combatant> hit = new HashSet<>();

    public StrikeInstance(Skill def, Combatant combatant) {
        super(def, combatant);
        this.dir = visualState.dir;

        StrikeConfig cfg = def.getShapeConfig() instanceof StrikeConfig
            ? (StrikeConfig) def.getShapeConfig()
            : new StrikeConfig(1, 1);

        this.strikeFromCol  = originCol + dir * cfg.getDashTiles();
        this.firstTargetCol = strikeFromCol + dir;
        this.hitTiles       = cfg.getHitTiles();
        this.row            = originRow;
    }

    @Override protected boolean launchOnActive() { return false; }

    @Override
    public void update(float delta, SkillContext ctx) {
        if (action.interrupted() || !combatant.isAlive()) {
            goHome(ctx);
            finish();
            return;
        }

        if(!dashed) {
            dashed = true;
            ctx.movementSystem.forceGridTeleport(combatant, strikeFromCol, row);
            setPhase(Phase.WINDUP, ctx);
        }

        switch (action.phase()) {
            case STARTUP -> {}
            case ACTIVE -> {
                if (visualState.phase != Phase.ACTIVE) enterHit(ctx);
                hitTargets(ctx);
                if (action.isLastFrameOf(Action.Phase.ACTIVE)) goHome(ctx);
            }
            case RECOVERY -> {
                if (visualState.phase != Phase.RECOVERY) setPhase(Phase.RECOVERY, ctx);
            }
            case DONE -> { goHome(ctx); finish(); return; }
        }
        visualState.phaseProgress = action.progress();
    }

    private void enterHit(SkillContext ctx) {
        setPhase(Phase.ACTIVE, ctx);
        visualState.hitTiles.clear();
        for(int i = 0; i < hitTiles; i++) {
            int col = firstTargetCol + dir * i;
            visualState.hitTiles.add(col);
            fireImpact(Battlefield.floorX(col), 0f, Battlefield.floorZ(row), ctx);
        }
    }

    private void hitTargets(SkillContext ctx) {
        for (int i = 0; i < hitTiles; i++) {
            Combatant target = ctx.battleState.combatantAt(firstTargetCol + dir * i, row);
            if (target == null || target.getTeam() == combatant.getTeam()) continue;
            if (hit.add(target)) applyEffectsTo(target, ctx);
        }
    }
    private void goHome(SkillContext ctx) {
        if (home) return;
        home = true;
        ctx.movementSystem.forceGridTeleport(combatant, originCol, originRow);
    }

    public void coveredTiles(TileSink sink) {
        if (visualState.phase == Phase.WINDUP || visualState.phase == Phase.ACTIVE) {
            for (int i = 0; i < hitTiles; i++) sink.tile(firstTargetCol + dir * i, row);
        }

    }
}
