package com.silverignis.skills.instances;

import com.silverignis.entities.Battlefield;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.Trigger;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.SkillInstance;
import com.silverignis.skills.SkillTargeting;
import com.silverignis.systems.combat.Combatant;

import java.util.HashSet;
import java.util.Set;

public class StrikeInstance extends SkillInstance {

    private SkillTargeting.StrikeGeometry strike;
    private final Set<Combatant> hit = new HashSet<>();

    public StrikeInstance(Skill def, Combatant combatant) {
        super(def, combatant);
    }

    @Override protected boolean launchOnActive() { return false; }

    @Override
    public void update(float delta, SkillContext ctx) {
        if (action.interrupted() || !combatant.isAlive()) {
            finish();
            return;
        }

        if (strike == null) {
            strike = castInfo.strike();
            // Never redirect a telegraphed strike if the path becomes blocked.
            if (!ctx.movementSystem.dash(combatant, strike.dashCol(), strike.row()) || !combatant.isAlive()) {
                finish();
                return;
            }
            for (int i = 0; i < strike.hitTiles(); i++) visualState.hitTiles.add(strike.hitCol(i));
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
        visualState.casterInHitstop = combatant.getActionController().inHitstop();
        visualState.phaseProgress = action.progress();
    }

    private void enterHit(SkillContext ctx) {
        setPhase(Phase.ACTIVE, ctx);
        for (int i = 0; i < strike.hitTiles(); i++) {
            int col = strike.hitCol(i);
            fireImpact(Battlefield.floorX(col), 0f, Battlefield.floorZ(strike.row()), ctx);
        }
    }

    private void hitTargets(SkillContext ctx) {
        for (int i = 0; i < strike.hitTiles(); i++) {
            Combatant target = ctx.battleState.combatantAt(strike.hitCol(i), strike.row());
            if (target == null || target.getTeam() == combatant.getTeam()) continue;
            if (hit.add(target) && applyEffectsTo(target, ctx)) {
                visualState.impactPos.set(Battlefield.floorX(strike.hitCol(i)), 0f, Battlefield.floorZ(strike.row()));
                visual.onTrigger(Trigger.STRIKE_HIT, visualState, ctx.particleEngine);
            }
        }
    }

    @Override public void coveredTiles(TileSink sink) {
        if (visualState.phase == Phase.WINDUP || visualState.phase == Phase.ACTIVE) {
            for (int i = 0; i < strike.hitTiles(); i++) sink.tile(strike.hitCol(i), strike.row());
        }
    }
}
