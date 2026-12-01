package com.silverignis.skills.instances;

import com.silverignis.components.Action;
import com.silverignis.entities.Battlefield;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.SkillInstance;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.systems.combat.Combatant;

import java.util.HashSet;
import java.util.Set;

public class BeamInstance extends SkillInstance {

    private static final int FADE_FRAMES = 15;

    private int fadeFrame = 0;
    private final Set<Combatant> hit = new HashSet<>();

    private final int row;
    private final int dir;

    public BeamInstance(Skill def, Combatant combatant) {
        super(def, combatant);
        this.row = originRow;
        this.dir = visualState.dir;
        visualState.nearCol = originCol + dir;
        visualState.farCol = dir > 0 ? Battlefield.COLS - 1 : 0;
    }

    @Override protected boolean launchOnActive() { return false; }

    @Override
    public void update(float delta, SkillContext ctx) {
        if (visualState.phase == Phase.RECOVERY) {
            visualState.phaseProgress = Math.min((float) ++fadeFrame / FADE_FRAMES, 1f);
            if (fadeFrame >= FADE_FRAMES) finish();
            return;
        }
        if (visualState.phase == null) setPhase(Phase.WINDUP, ctx);

        boolean cut = action.interrupted() || !combatant.isAlive();
        if (cut && visualState.phase == Phase.WINDUP) { finish(); return; }
        if (cut || action.reached(Action.Phase.RECOVERY)) {
            setPhase(Phase.RECOVERY, ctx);
            return;
        }

        if (action.phase() == Action.Phase.ACTIVE) {
            if (visualState.phase != Phase.ACTIVE){
                setPhase(Phase.ACTIVE, ctx);
                onFire(ctx);
            }
            hitTargets(ctx);
        }
        visualState.phaseProgress = action.progress();
    }

    protected void onFire(SkillContext ctx) { }

    private void hitTargets(SkillContext ctx) {
        for (Combatant target : ctx.battleState.opposingOnRow(combatant, row)) {
            if ((target.getCol() - originCol) * dir > 0 && hit.add(target)) applyEffectsTo(target, ctx);
        }
    }

    @Override
    public void coveredTiles(TileSink sink) {
        if (visualState.phase != Phase.ACTIVE) return;
        for (int c = originCol + dir; c >= 0 && c < Battlefield.COLS; c += dir) sink.tile(c, row);
    }
}
