package com.silverignis.skills.instances;

import com.silverignis.entities.Battlefield;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.SkillInstance;
import com.silverignis.skills.SkillTargeting;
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
    private final Set<Combatant> hit = new HashSet<>();

    public StrikeInstance(Skill def, Combatant combatant) {
        super(def, combatant);
        this.dir = visualState.dir;

        var strike = SkillTargeting.strike(def.getShapeConfig(), originCol, originRow, dir);
        this.strikeFromCol = strike.dashCol();
        this.firstTargetCol = strike.firstHitCol();
        this.hitTiles = strike.hitTiles();
        this.row = strike.row();
    }

    @Override protected boolean launchOnActive() { return false; }

    @Override
    public void update(float delta, SkillContext ctx) {
        if (action.interrupted() || !combatant.isAlive()) {
            finish();
            return;
        }

        if(!dashed) {
            dashed = true;
            ctx.movementSystem.dash(combatant, strikeFromCol, row);
            if (!combatant.isAlive()) {
                finish();
                return;
            }
            setPhase(Phase.WINDUP, ctx);
        }

        switch (action.phase()) {
            case STARTUP -> {}
            case ACTIVE -> {
                if (visualState.phase != Phase.ACTIVE) enterHit(ctx);
                hitTargets(ctx);
            }
            case RECOVERY -> {
                if (visualState.phase != Phase.RECOVERY) setPhase(Phase.RECOVERY, ctx);
            }
            case DONE -> { finish(); return; }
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
    public void coveredTiles(TileSink sink) {
        if (visualState.phase == Phase.WINDUP || visualState.phase == Phase.ACTIVE) {
            for (int i = 0; i < hitTiles; i++) sink.tile(firstTargetCol + dir * i, row);
        }

    }
}
