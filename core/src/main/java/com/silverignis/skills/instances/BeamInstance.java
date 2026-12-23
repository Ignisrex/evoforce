package com.silverignis.skills.instances;

import com.silverignis.components.Action;
import com.silverignis.entities.Battlefield;
import com.silverignis.skills.HitData;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.SkillInstance;
import com.silverignis.skills.SkillTargeting;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.VisualEvent;
import com.silverignis.systems.combat.Combatant;

import java.util.HashSet;
import java.util.Set;

public class BeamInstance extends SkillInstance {

    private static final int FADE_FRAMES = 15;
    private static final int TICK_FRAMES = 7;
    private static final float LAST_TICK_STUN = 1.5f;

    private int fadeFrame = 0;
    private final int ticks;
    private int nextTick = 0;
    private final Set<Combatant> hit = new HashSet<>();

    private final int row;
    private final int dir;

    public BeamInstance(Skill def, Combatant combatant) {
        super(def, combatant);
        this.dir = visualState.dir;
        var beam = SkillTargeting.beam(originCol, originRow, dir);
        this.row = beam.row();
        this.ticks = (def.getFrames().active() + TICK_FRAMES - 1) / TICK_FRAMES;
        visualState.startupFrames = def.getFrames().startup();
        visualState.activeFrames = def.getFrames().active();
        visualState.nearCol = beam.firstCol();
        visualState.farCol = beam.lastCol();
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
        if (cut) interrupted();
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
            if (action.frame() >= nextTick) {
                int pulse = nextTick / TICK_FRAMES;
                visual.onEvent(new VisualEvent.Pulse(pulse), visualState, ctx.particleEngine);
                hitTargets(pulse, ctx);
                nextTick += TICK_FRAMES;
            }
        }
        visualState.phaseProgress = action.progress();
    }

    protected void onFire(SkillContext ctx) { }

    @Override
    protected HitData hitFor(int part, int parts) {
        HitData hit = def.getHit();
        if (part < parts - 1) return hit;
        return new HitData((int) (hit.hitstun() * LAST_TICK_STUN), hit.hitstop(), hit.freezesCaster());
    }

    private void hitTargets(int tick, SkillContext ctx) {
        for (Combatant target : ctx.battleState.opposingOnRow(combatant, row)) {
            if ((target.getCol() - originCol) * dir <= 0) continue;
            if (applyEffectsTo(target, ctx, tick, ticks, hit.contains(target))) hit.add(target);
        }
    }

    @Override
    public void coveredTiles(TileSink sink) {
        if (visualState.phase != Phase.ACTIVE) return;
        for (int c = originCol + dir; c >= 0 && c < Battlefield.COLS; c += dir) sink.tile(c, row);
    }
}
