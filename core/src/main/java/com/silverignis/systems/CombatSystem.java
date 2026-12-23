package com.silverignis.systems;

import com.silverignis.systems.combat.ContactResult;
import com.silverignis.visuals.VisualScene;

import com.silverignis.components.*;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.Channel;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.render.WorldRenderer;
import com.silverignis.render.RenderContext;
import com.silverignis.skills.*;
import com.silverignis.skills.elements.Element;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.skills.instances.ProjectileInstance;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.DamageSystem;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.event.HealEvent;
import com.silverignis.systems.combat.event.TriggerEvent;

import java.util.*;

public class CombatSystem {

    private final BattleState battleState;
    private final ParticleEngine particleEngine;
    private final SkillContext ctx;

    private static final float PANEL_BOOST = 1.5f;
    private final BattleTurns turns;
    private final Map<Combatant, Float> panelStand = new HashMap<>();

    private final VisualScene visuals = new VisualScene();
    private final List<SkillInstance> active = new ArrayList<>();

    private record PendingCast(Skill skill, CastInfo castInfo) {}
    private final Map<Combatant, ArrayDeque<PendingCast>> pending = new HashMap<>();

    public CombatSystem(BattleState battleState,
                        DamageSystem damageSystem,
                        TriggerBus triggerBus,
                        MovementSystem movementSystem,
                        ParticleEngine particleEngine,
                        ManaPool mana,
                        SkillVars skillVars, BattleTurns turns) {
        this.turns = turns;
        this.battleState    = battleState;
        this.particleEngine = particleEngine;
        this.ctx = new SkillContext(battleState, damageSystem, triggerBus,
                                    movementSystem, this, particleEngine, mana, skillVars);
    }

    /** Create and spawn a fresh instance for {@code skill}, cast by {@code combatant}. */
    private void spawn(Skill skill, Combatant combatant, CastInfo castInfo){
        SkillInstance inst = SkillFactory.create(skill, combatant);
        inst.setCastInfo(castInfo);
        inst.setAction(combatant.getActionController().begin(skill.getFrames(), skill.getPose()));
        GridPosition pos = combatant.getGridPosition();
        Battlefield.PanelType panel = battleState.battlefield.getPanel(pos.getCol(), pos.getRow());

        if(panel.element != Element.NONE && panel.element == inst.getDef().getElement()) inst.setPanelBoost(PANEL_BOOST);
        active.add(inst);
    }

    /** Spawn an already-built instance — for derived/synthetic instances (e.g. a lingering cloud). */
    public void spawn(SkillInstance instance){
        active.add(instance);
    }

    public void update(float delta) {
        visuals.tick(delta);
        stepChains();
        settleCombos();

        // Iterate over a snapshot index so an instance that spawns another
        // mid-update doesn't get double-ticked this frame.
        for (int i = 0, n = active.size(); i < n; i++){
            active.get(i).tick(delta, ctx);
        }

        resolveProjectileClashes();

        for (SkillInstance instance : active) instance.transferVisuals(visuals);
        active.removeIf(SkillInstance::isFinished);
    }

    private void stepChains() {
        for (var entry : pending.entrySet()) {
            Combatant combatant = entry.getKey();
            ArrayDeque<PendingCast> queue = entry.getValue();
            if(!combatant.isAlive()) { queue.clear(); continue; }
            while (!queue.isEmpty()
                    && combatant.getActionController().canChain()
                    && !combatant.getStatusContainer().blocksCasting()) {
                PendingCast next = queue.poll();
                cast(combatant, next.skill(), next.castInfo());
                if (!combatant.isAlive()) queue.clear();
            }
        }
    }

    private void settleCombos() {
        settle(battleState.player);
        for (Combatant enemy : battleState.enemies) settle(enemy);
    }

    private void settle(Combatant combatant) {
        ActionController actions = combatant.getActionController();
        if (actions.current() != null) return;
        if (!combatant.isAlive()) {
            ctx.movementSystem.forgetHome(combatant);
        } else if (actions.isStunned()) {
            if (!actions.inHitstop()) ctx.movementSystem.recoilHome(combatant);
        } else {
            ctx.movementSystem.returnHome(combatant);
        }
    }

    public boolean hasPending(Combatant combatant) {
        ArrayDeque<PendingCast> queue = pending.get(combatant);
        return queue != null && !queue.isEmpty();
    }

    public ContactResult registerHit(Combatant attacker, Combatant target, HitData hit, Action attackerAction, boolean repeat) {
        if (!target.isAlive()) return ContactResult.HIT;
        ActionController victim = target.getActionController();
        if (hit.hitstun() > 0) {
            if (repeat) victim.restun(hit.hitstun()); else victim.stun(hit.hitstun());
            ArrayDeque<PendingCast> queue = pending.get(target);
            if (queue != null) queue.clear();
        }
        if (hit.hitstop() > 0) {
            victim.hitstop(hit.hitstop());
            ActionController mine = attacker.getActionController();
            boolean freezeCaster = hit.freezesCaster() && mine.current() == attackerAction;
            if (freezeCaster) mine.hitstop(hit.hitstop());
            return new ContactResult(ContactResult.Outcome.HIT, freezeCaster ? hit.hitstop() : 0, hit.hitstop());
        }
        return ContactResult.HIT;
    }

    public void tickStatuses(){
        if (battleState.player.isAlive()){
            battleState.player.getStatusContainer().tick();
        }

        for (var enemy : battleState.enemies){
            if(!enemy.isAlive()) continue;
            enemy.getStatusContainer().tick();
        }
    }

    public void tickPanels(float delta) {
        tickPanelFor(battleState.player, delta);
        for (Combatant c : battleState.enemies) tickPanelFor(c, delta);
    }

    private void tickPanelFor(Combatant combatant, float delta) {
        if (!combatant.isAlive()) { panelStand.remove(combatant); return; }
        GridPosition pos = combatant.getGridPosition();
        Battlefield.PanelType panel = battleState.battlefield.getPanel(pos.getCol(), pos.getRow());
        if (!panel.ticksHp()) { panelStand.remove(combatant); return; }

        float t = panelStand.getOrDefault(combatant, 0f) + delta;
        if (t >= panel.tickInterval) {
            t -= panel.tickInterval;
            if (panel.hpPerTick < 0) {
                ctx.damageSystem.apply(new DamageEvent(null, combatant, -panel.hpPerTick, DamageEvent.Source.PANEL, null));
            } else {
                ctx.damageSystem.heal(new HealEvent(combatant, panel.hpPerTick));
            }
        }
        panelStand.put(combatant, t);
    }

    private void resolveProjectileClashes() {
        for (int i = 0; i < active.size(); i++) {
            SkillInstance ai = active.get(i);
            if (ai.isResolved() || !ai.isLaunched() || !(ai instanceof ProjectileInstance)) continue;
            ProjectileInstance a = (ProjectileInstance) ai;

            for (int j = i + 1; j < active.size(); j++) {
                SkillInstance bi = active.get(j);
                if (bi.isResolved() || !bi.isLaunched() || !(bi instanceof ProjectileInstance)) continue;
                ProjectileInstance b = (ProjectileInstance) bi;
                if (a.getCaster().getTeam() == b.getCaster().getTeam()) continue;
                if (a.getRow() != b.getRow()) continue;

                // Within half a tile of each other, measured in columns — so the
                // clash window is the same on every row.
                if (Math.abs(a.getColPos() - b.getColPos()) > 0.5f) continue;

                spawnClash(a, b);
                a.finish();
                b.finish();
                break;
            }
        }
    }

    /** How high above the floor the impact burst centers — projectiles fly at sprite height. */
    private static final float IMPACT_HEIGHT = 0.35f;

    private void spawnClash(ProjectileInstance a, ProjectileInstance b) {
        float midCol = (a.getColPos() + b.getColPos()) * 0.5f;
        float x = Battlefield.floorX(midCol);
        float z = Battlefield.floorZ(a.getRow());
        a.fireClash(x, IMPACT_HEIGHT, z, particleEngine);
        b.fireClash(x, IMPACT_HEIGHT, z, particleEngine);
    }

    public void submitRenderables(WorldRenderer renderer, RenderContext rc) {
        visuals.submit(renderer, rc);
        for (SkillInstance s : active) {
            if(s.isFinished()) continue;
            s.submit(renderer, rc);
        }
    }

    public void finishAll() {
        for (SkillInstance inst : active) inst.finish();
        closeVisuals();
        battleState.player.getActionController().interrupt();
        for( var e : battleState.enemies) e.getActionController().interrupt();
        pending.clear();
        active.clear();
    }

    public void closeVisuals() {
        if (visuals.isClosed()) return;
        for (SkillInstance instance : active) instance.cancelVisual();
        visuals.close();
        if (particleEngine != null) particleEngine.clear(Channel.COMBAT);
    }

    /**
     * The one definition of "cast a skill": gate, start the cooldown, spawn.
     * Player input and enemy AI both route through here — each used to carry its
     * own copy of these checks, and the copies disagreed.
     *
     * @return whether the skill actually fired.
     */
    public boolean tryCast(Combatant combatant, Skill skill) {
        return tryCast(combatant, skill, null);
    }

    public boolean tryCast(Combatant combatant, Skill skill, SkillTargeting.Pattern announced) {
        if (!combatant.canUse(skill)) return false;
        CastInfo info = announced instanceof SkillTargeting.StrikeGeometry strike
            ? CastInfo.DIRECT.withStrike(strike) : CastInfo.DIRECT;
        cast(combatant, skill, info);
        return true;
    }

    /**
     * Cast that skips the gate. Staged slot fires and released bursts use this:
     * the card was filtered against cooldowns when it was staged and has already
     * been popped off the slot by now, so re-gating would silently swallow it
     * instead of refusing it.
     */
    public void cast(Combatant combatant, Skill skill, CastInfo castInfo) {
        CastInfo committed = castInfo.onTurn(turns.number());
        if (skill.getShape() == Skill.Shape.STRIKE && committed.strike() == null) {
            committed = committed.withStrike(planStrike(combatant, skill));
        }
        combatant.getCaster().startCooldown(skill);
        ctx.triggerBus.fire(new TriggerEvent(Trigger.ON_SKILL_RESOLVED, combatant, skill));
        // A lethal cast reaction spends the committed card but stops the windup.
        if (combatant.isAlive()) spawn(skill, combatant, committed);
    }

    public void cast(Combatant combatant, Skill skill){
        cast(combatant, skill, CastInfo.DIRECT);
    }

    /** Read-only. AI warnings and unannounced casts use the same pre-cast board and growth rules. */
    public SkillTargeting.StrikeGeometry planStrike(Combatant caster, Skill skill) {
        int dir = caster.getTeam() == Team.PLAYER ? 1 : -1;
        int row = caster.getRow();
        return SkillTargeting.strike(skill.getShapeConfig(), caster.getCol(), row, dir,
            Keywords.cultivated(skill, ctx.skillVars, caster), col -> battleState.tilesOccupied(col, row));
    }

    public void loadSkill(Combatant combatant, Skill skill, SlotKey from) {
        combatant.getCaster().loadSkill(skill, from);
    }

    public void resolveLoadedSkills(Combatant combatant) {
        Caster caster = combatant.getCaster();
        List<Caster.LoadedSkill> loaded = caster.releaseLoadedSkills();

        //handle advance skill check or rapid cast
        Skill advanced = null; //matchRecipe(loaded) -> future impl
        if(advanced != null) {
            cast(combatant, advanced);
        } else {
            ArrayDeque<PendingCast> queue = pending.computeIfAbsent(combatant, k -> new ArrayDeque<>());
            for (int i =0; i < loaded.size(); i++) {
                queue.add(new PendingCast(loaded.get(i).skill(), new CastInfo(loaded.get(i).from(), i)));
            }
        }
    }

    public void collectCoveredTiles(SkillInstance.TileSink sink) {
        for (SkillInstance s : active) {
            if (!s.isResolved() && s.isLaunched()) s.coveredTiles(sink);
        }
    }

    public boolean hasActive(){
        for (SkillInstance s : active) if (!s.isResolved()) return true;
        return false;
    }

}
