package com.silverignis.skills;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.components.*;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.WorldRenderer;
import com.silverignis.render.SceneRenderable;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.visuals.Phase;
import com.silverignis.skills.visuals.SkillVisual;
import com.silverignis.skills.visuals.SkillVisuals;
import com.silverignis.skills.visuals.VisualEvent;
import com.silverignis.visuals.VisualScene;
import com.silverignis.skills.visuals.VisualState;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.ContactResult;
import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.event.HealEvent;

/**
 * One execution of a skill. Origin is snapshotted at construction, so the
 * fire-time tile stays valid even if the caster moves.
 *
 * Holds no context: the simulation arrives as a {@link SkillContext} parameter
 * on {@link #update}, and rendering gets a {@link RenderContext} on
 * {@link #render}. An instance therefore cannot reach the camera while ticking,
 * nor the battle while drawing.
 *
 * The instance is pure sim. It writes a {@link VisualState} (anchors, phase,
 * progress) and fires {@link VisualEvent}s; the {@link SkillVisual} resolved from
 * the skill id owns everything about how that looks.
 */
public abstract class SkillInstance implements SceneRenderable {

    protected final Skill def;
    protected final Combatant combatant;
    protected final Caster caster;
    protected final GridPosition pos;

    /** Logical caster position at the moment the skill was fired. */
    protected final int originCol;
    protected final int originRow;
    protected final float worldZ;

    private boolean resolved  = false;

    protected final SkillVisual visual;
    protected final VisualState visualState = new VisualState();
    private boolean castFired = false;
    private boolean launched = false;
    // Last tick's values of the moving VisualState fields, so render can draw between ticks.
    private final Vector3 prevBody = new Vector3(), prevCaster = new Vector3();
    private final Vector3 simBody = new Vector3(), simCaster = new Vector3();
    private float prevProgress, prevElapsed;
    private Phase prevPhase;
    private boolean hasPrev = false;
    //cached for end state
    private ParticleEngine engine;
    protected float panelBoost = 1f;
    protected CastInfo castInfo = CastInfo.DIRECT;
    protected Action action = Action.FREE;

    protected SkillInstance(Skill def, Combatant combatant) {
        this.def       = def;
        this.combatant = combatant;
        this.caster    = this.combatant.getCaster();
        this.pos       = this.combatant.getGridPosition();
        this.originCol = pos.getCol();
        this.originRow = pos.getRow();
        this.worldZ    = Battlefield.floorZ(originRow);

        this.visual = SkillVisuals.create(def.getId());
        visualState.dir = combatant.getTeam() == Team.PLAYER ? 1 : -1;
        visualState.row = originRow;
        visualState.element = def.getElement();
    }

    public Skill        getDef()       { return def; }
    public Combatant    getCombatant() { return combatant; }
    public Caster       getCaster()    { return caster; }
    public GridPosition getPos()       { return pos; }

    /** Gameplay is over: END fired so the visual stops its
     *  emitters. The instance stays until the visual is done too. */
    public final void finish() {
        if (resolved) return;
        resolved = true;
        if (engine != null) visual.onEvent(VisualEvent.Lifecycle.END, visualState, engine);
    }

    protected final void interrupted() {
        visual.onEvent(VisualEvent.Lifecycle.INTERRUPTED, visualState, engine);
    }

    public final void transferVisuals(VisualScene scene) {
        visual.transferTo(scene);
    }

    public final void cancelVisual() {
        visual.cancel();
    }

    /** Gameplay done: effects applied. What sim queries consult. */
    public final boolean isResolved() { return resolved; }

    /** False for shapes that act during startup; the rest wait for ACTIVE. */
    protected boolean launchOnActive() { return true; }

    public final boolean isLaunched() { return launched; }

    /** Removable: gameplay done AND the visual has nothing left to show. */
    public final boolean isFinished() { return resolved && visual.isDone(); }

    protected boolean applyEffectsTo(Combatant target, SkillContext ctx) {
        return applyEffectsTo(target, ctx, 0, 1, false);
    }

    /** One part of a hit split into {@code parts}. A repeat part rolls no statuses and
     *  does not step the target's stun decay. Returns whether the damage landed. */
    protected boolean applyEffectsTo(Combatant target, SkillContext ctx, int part, int parts, boolean repeat) {
        if (target == null || !target.isAlive()) return false;

        boolean opponent = target.getTeam() != combatant.getTeam();
        var point = new VisualEvent.Point(Battlefield.floorX(target.getCol()), 0, Battlefield.floorZ(target.getRow()));
        ContactResult result = ContactResult.NONE;
        boolean landed = true;
        for (Effect e : def.getEffects()) {
            switch (e.getType()) {
                case DAMAGE:
                    Stats casterStats = combatant.getStats();
                    StatusContainer casterStatus = combatant.getStatusContainer();
                    float powerMul = casterStatus.has(StatusType.POWER_UP) ? 3f : 1f;
                    float magicMul = casterStatus.has(StatusType.MAGIC_UP) ? 3f : 1f;
                    int scaledBase = e.getValue()
                        + Math.round(casterStats.getPower() * powerMul * def.getPowerScale())
                        + Math.round(casterStats.getMagic() * magicMul * def.getMagicScale());
                    scaledBase = Math.round(scaledBase * panelBoost);
                    DamageEvent ev = new DamageEvent(combatant, target, scaledBase, DamageEvent.Source.SKILL, def);
                    ev.part = part;
                    ev.parts = parts;
                    result = ctx.damageSystem.resolve(ev);
                    landed = result.landed();
                    break;
                case HEAL:
                    ctx.damageSystem.heal(new HealEvent(target, e.getValue()));
                    break;
                case APPLY_STATUS:
                    if (!landed || repeat) break;
                    if (MathUtils.random(99) < e.getChance()) {
                        target.getStatusContainer().apply(e.createStatus());
                    }
                    break;
                case KNOCKBACK:
                    if (!landed) break;
                    //reserved
                    break;
            }
        }

        if (landed && opponent) {
            result = ctx.combatSystem.registerHit(combatant, target, hitFor(part, parts), action, repeat);
        }
        if (opponent) notifyContact(target, point, result, ctx);
        return landed;
    }

    /** Secondary damage has its own resolution but never registers a second stun. */
    protected final void bonusDamage(Combatant target, int amount, SkillContext ctx) {
        var point = new VisualEvent.Point(Battlefield.floorX(target.getCol()), .35f, Battlefield.floorZ(target.getRow()));
        var result = ctx.damageSystem.resolve(new DamageEvent(combatant, target, amount, DamageEvent.Source.SKILL, def));
        notifyContact(target, point, result, ctx);
        fireImpact(point.x(), point.y(), point.z(), ctx);
    }

    private void notifyContact(Combatant target, VisualEvent.Point point, ContactResult result, SkillContext ctx) {
        if (result.outcome() == ContactResult.Outcome.NO_CONTACT) return;
        VisualEvent.Tracking tracking = () -> target.isAlive()
            ? new VisualEvent.Point(Battlefield.floorX(target.getVisualCol()), 0, Battlefield.floorZ(target.getVisualRow()))
            : null;
        visual.onEvent(new VisualEvent.Contact(point, result, tracking), visualState, ctx.particleEngine);
    }

    /** Hit data for one part of a split hit; shapes may vary it by part. */
    protected HitData hitFor(int part, int parts) { return def.getHit(); }

    public interface TileSink { void tile(int col, int row); }

    public void coveredTiles(TileSink sink){}

    /** The one entry point CombatSystem calls each frame: gameplay sim while
     *  unresolved, visual clock always — a visual may outlive its gameplay. */
    public final void tick(float delta, SkillContext ctx) {
        if (engine == null) engine = ctx.particleEngine;
        if (!launched) {
            if (launchOnActive()) {
                if (action.interrupted()) { interrupted(); finish(); return; }
                if (!action.reached(Action.Phase.ACTIVE)) return;
            }
            launched = true;
        }
        if (castFired) {
            prevBody.set(visualState.bodyPos);
            prevCaster.set(visualState.casterPos);
            prevProgress = visualState.phaseProgress;
            prevElapsed = visualState.elapsed;
            prevPhase = visualState.phase;
            hasPrev = true;
        } else {
            castFired = true;
            writeCasterPos();
            visual.onEvent(VisualEvent.Lifecycle.CAST, visualState, ctx.particleEngine);
        }
        if (!resolved) update(delta, ctx);
        visualState.elapsed += delta;
        writeCasterPos();
        visualState.casterInHitstop = combatant.getActionController().inHitstop();
        visual.tick(delta, visualState);
    }

    /** Enter a phase: resets progress and fires the phase's trigger once.
     *  Subclasses keep ownership of durations and write phaseProgress each tick. */
    protected final void setPhase(Phase phase, SkillContext ctx) {
        visualState.phase = phase;
        visualState.phaseProgress = 0f;
        visual.onEvent(new VisualEvent.Enter(phase), visualState, ctx.particleEngine);
    }

    protected final void fireImpact(float x, float y, float z, SkillContext ctx) {
        visualState.impactPos.set(x, y, z);
        visual.onEvent(new VisualEvent.Impact(new VisualEvent.Point(x, y, z)), visualState, ctx.particleEngine);
    }

    /** CLASH comes from CombatSystem, which has the engine but no context. */
    public final void fireClash(float x, float y, float z, ParticleEngine engine) {
        visualState.impactPos.set(x, y, z);
        visual.onEvent(new VisualEvent.Clash(new VisualEvent.Point(x, y, z)), visualState, engine);
    }

    public abstract void update(float delta, SkillContext ctx);

    public float depth() { return worldZ; }

    public void submit(WorldRenderer renderer, RenderContext rc) {
        if (castFired) visual.submit(renderer, rc, visualState, this);
    }

    public RenderLayer layer() { return visual.layer(); }

    @Override
    public void render(RenderContext rc) {
        // An instance spawned mid-tick (the lob's cloud) is submitted for
        // render before its first tick: no CAST yet, no phase, nothing to draw.
        if (!castFired) return;
        if (!hasPrev) { visual.render(rc, visualState); return; }

        VisualState s = visualState;
        float a = rc.alpha;
        simBody.set(s.bodyPos);
        simCaster.set(s.casterPos);
        float simProgress = s.phaseProgress, simElapsed = s.elapsed;

        s.bodyPos.set(prevBody).lerp(simBody, a);
        s.casterPos.set(prevCaster).lerp(simCaster, a);
        s.elapsed = prevElapsed + (simElapsed - prevElapsed) * a;
        if (s.phase == prevPhase) s.phaseProgress = prevProgress + (simProgress - prevProgress) * a;

        visual.render(rc, s);

        s.bodyPos.set(simBody);
        s.casterPos.set(simCaster);
        s.phaseProgress = simProgress;
        s.elapsed = simElapsed;
    }

    /** Caster anchor from the tweened visual tile, so a look riding the caster
     *  (aura, halo) follows a mid-step dash instead of snapping. */
    private void writeCasterPos() {
        visualState.casterPos.set(Battlefield.floorX(combatant.getVisualCol()), 0f,
                                  Battlefield.floorZ(combatant.getVisualRow()));
    }

    public void setPanelBoost(float v) { panelBoost = v; }

    public void setCastInfo(CastInfo v) { castInfo = v; }

    public void setAction(Action v) { action = v;}
}
