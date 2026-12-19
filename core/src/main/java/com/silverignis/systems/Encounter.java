package com.silverignis.systems;

import com.silverignis.animation.AnimController;
import com.silverignis.animation.AnimState;
import com.silverignis.components.*;
import com.silverignis.entities.Battlefield;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.Player;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillInstance;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.skills.slots.SkillSlots;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.systems.ai.EnemyAi;
import com.silverignis.systems.ai.EnemyIntent;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.DamageSystem;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.TriggerListener;
import com.silverignis.systems.staging.StagingSession;
import com.silverignis.traits.TraitsContainer;
import com.silverignis.util.PanelGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * One battle: its roster, its systems, and its fixed-step tick. Knows nothing
 * about screens, cameras or the run — it is handed a player and a roster, and
 * reports an {@link Outcome} rather than acting on one.
 *
 * Unlike the Godot port, this exposes a single {@link #tick} instead of separate
 * phases. It can: {@code PlayState.fixedUpdate} applies input before the tick, so
 * the loaded-burst release already happens outside the tick. In Godot everything
 * lives in {@code _Process}, which forces the release between two phases and so
 * forces the phases apart.
 */
public final class Encounter {

    public enum Outcome { ONGOING, VICTORY, DEFEAT }

    private final BattleState battleState;
    private final MovementSystem movementSystem;
    private final CombatSystem combatSystem;
    private final List<EnemyAi> enemyAis = new ArrayList<>();
    private final ManaPool mana;
    private final BattleTurns turns;
    private StagingSession staging;

    // Not exposed: nothing outside the encounter has any business publishing
    // trigger events or applying damage directly.
    private final TriggerBus triggerBus;
    private final DamageSystem damageSystem;

    private final SkillVars skillVars;

    /**
     * Step order matters: the combatants and their systems exist first, and only
     * then do traits apply — slot capacity is recomputed absolute, and every
     * combatant subscribes to the fresh per-battle bus.
     */
    private Encounter(Player player, List<Enemy> enemies, ManaStats manaStats, ParticleEngine particles) {
        this.mana           = new ManaPool(manaStats);
        this.triggerBus     = new TriggerBus();
        this.damageSystem   = new DamageSystem(triggerBus);
        Battlefield battlefield = new Battlefield(PanelGenerator.generateMixedPanels());
        this.battleState    = new BattleState(battlefield, player, enemies);
        this.turns = new BattleTurns(battleState, triggerBus);
        this.movementSystem = new MovementSystem(battleState, triggerBus);
        this.skillVars      = new SkillVars();
        this.combatSystem   = new CombatSystem(battleState, damageSystem, triggerBus,
                                               movementSystem, particles, mana, skillVars);

        bindStatuses(player, particles);
        for (Enemy e : enemies) {
            bindStatuses(e, particles);
            enemyAis.add(new EnemyAi(e));
        }

        player.getCaster().clearCooldowns();
        TraitsContainer traits = player.getCaster().getTraits();
        player.getSlots().setSlotCapacity(SkillSlots.BASE_CAPACITY + traits.slotCapacityBonus());
        traits.applyBattleHooks(player, triggerBus, damageSystem);
        for (Enemy e : enemies) e.getCaster().getTraits().applyBattleHooks(e, triggerBus, damageSystem);

    }

    /**
     * Assemble a battle from an already-built player and roster. The mana bar is
     * built here and dies with the fight; only its capacity and regen come from
     * the run, so no caller has to remember to reset it.
     */
    public static Encounter create(Player player, List<Enemy> enemies,
                                   ManaStats manaStats, ParticleEngine particles) {
        return new Encounter(player, enemies, manaStats, particles);
    }

    // ── accessors ─────────────────────────────────────────────────────────

    private void bindStatuses(Combatant actor, ParticleEngine particles) {
        actor.getStatusContainer().bind(new StatusContext(actor, damageSystem, triggerBus,
            battleState.battlefield, turns, particles));
    }

    public BattleState battleState() { return battleState; }
    public Player player()           { return battleState.player; }
    public List<Enemy> enemies()     { return battleState.enemies; }
    public ManaPool mana()           { return mana; }
    public BattleTurns turns()       { return turns; }

    /** Initial entry starts turn one. Later entries require mana and a clear burst queue. */
    public boolean tryBeginPlanning() {
        if (turns.number() > 0 && (!mana.canOpenMenu() || combatSystem.hasPending(player()))) return false;
        if (!turns.beginPlanning(() -> Keywords.expireBargains(skillVars, player()))) return false;
        staging = StagingSession.open(player(), mana);
        return true;
    }

    public StagingSession staging() {
        if (staging == null) throw new IllegalStateException("No active staging session");
        return staging;
    }

    /** The exit animation has finished. A pass and a committed loadout resume the same turn. */
    public void beginCombat() {
        if (staging().state() == StagingSession.State.OPEN) throw new IllegalStateException("Draft still open");
        staging = null;
        turns.beginCombat();
    }

    /** Public because presentation submits its renderables and drains its tiles.
     *  Wrapping the whole API in delegates would be ceremony. */
    public CombatSystem combat() { return combatSystem; }

    /** Listening is open to presentation; publishing stays inside the encounter. */
    public void listen(Trigger trigger, Combatant subject, TriggerListener listener) {
        triggerBus.subscribe(trigger, subject, listener);
    }

    // ── per-tick ──────────────────────────────────────────────────────────

    /** Order is the legacy PlayState ordering and is load-bearing. Always called
     *  with {@link FixedStepClock#DT}. */
    public void tick(float delta) {
        if (!turns.inCombat()) {
            if (turns.phase() == BattleTurns.Phase.FINISHED) {
                for (Enemy enemy : enemies()) {
                    if (enemy.isDying()) enemy.getAnimController().update(delta, false);
                }
            }
            return;
        }
        battleState.player.update(delta);
        for (Enemy e : battleState.enemies) e.update(delta);

        // Miasma on the player slows the bar; enemy miasma slows their caster
        // instead (see Enemy.update) — who a recoveryFactor bites is decided
        // by which tick site reads it.
        mana.update(delta * battleState.player.getStatusContainer().recoveryFactor());
        Keywords.tickStagedTime(skillVars, battleState.player, delta);

        for (EnemyAi ai : enemyAis) {
            ai.update(delta, battleState, movementSystem,
                      skill -> combatSystem.tryCast(ai.getCombatant(), skill));
        }

        combatSystem.tickStatuses();
        combatSystem.tickPanels(delta);
        combatSystem.update(delta);
        for (EnemyAi ai : enemyAis) ai.cancelIfInvalid();

        advanceAction(battleState.player);
        for(Enemy e : battleState.enemies) advanceAction(e);
    }

    private static void advanceAction(Combatant combatant) {
        ActionController actions = combatant.getActionController();
        if(!combatant.isAlive()) { actions.interrupt(); actions.dropGuard(); }

        Action action = actions.current();
        AnimController anim = combatant.getAnimController();
        anim.holdAction(action != null);
        anim.holdHurt(actions.isStunned());
        if (actions.isStunned()) anim.showAction(AnimState.HURT);
        if (action != null){
            anim.showAction(action.reached(Action.Phase.ACTIVE) ? action.pose().release : action.pose().windup);
            if (actions.inHitstop() && action.reached(Action.Phase.ACTIVE)) anim.skipToEnd();
        }
        actions.advance();
    }

    /**
     * Victory once every enemy is dead *and* finished fading — {@code isDead()}
     * waits on the death animation, which is what the transition delay rides on.
     * An empty roster counts as cleared.
     */
    public Outcome outcome() {
        if (!battleState.player.isAlive()) return Outcome.DEFEAT;
        for (Enemy e : battleState.enemies) if (!e.isDead()) return Outcome.ONGOING;
        return Outcome.VICTORY;
    }

    // ── actions ───────────────────────────────────────────────────────────

    public boolean tryMove(Combatant combatant, Direction dir) {
        return movementSystem.tryGridStep(combatant, dir);
    }

    /** Returns whether the guard went up. */
    public boolean raiseGuard(Combatant combatant, boolean parry) {
        return combatant.isAlive() && !combatant.getStatusContainer().blocksAttack()
            && combatant.getActionController().raiseGuard(parry);
    }

    public void dropGuard(Combatant combatant) { combatant.getActionController().dropGuard(); }

    public boolean tryCast(Combatant combatant, Skill skill) {
        return combatSystem.tryCast(combatant, skill);
    }

    public void cast(Combatant combatant, Skill skill) {
        combatSystem.cast(combatant, skill);
    }

    public void loadSkill(Combatant combatant, Skill skill, SlotKey from) {
        combatSystem.loadSkill(combatant, skill, from);
    }

    public SkillVars skillVars() { return this.skillVars; }

    public void releaseLoadedSkills(Combatant combatant) {
        combatSystem.resolveLoadedSkills(combatant);
    }

    public void collectCoveredTiles(SkillInstance.TileSink sink) {
        combatSystem.collectCoveredTiles(sink);
    }

    public void collectEnemyWarnings(EnemyIntent.Sink sink) {
        for (EnemyAi ai : enemyAis) ai.collectWarning(sink);
    }

    /** Battle-end cleanup: cancel every running skill so its visuals free themselves. */
    public void finish() {
        combatSystem.finishAll();
        player().getStatusContainer().clear();
        for (Enemy enemy : enemies()) enemy.getStatusContainer().clear();
    }

    /**
     * Slots and any loaded burst are per-battle — they must not ride the
     * persistent profile into the next fight.
     *
     * Does not drain mana, matching existing behaviour: the pool is drained when
     * a GameScreen is built, not when one ends. The Godot port drains here
     * instead. Part of the unresolved question of who owns the pool's lifetime.
     */
    public void resetStaging() {
        battleState.player.getCaster().resetStaging();
    }
}
