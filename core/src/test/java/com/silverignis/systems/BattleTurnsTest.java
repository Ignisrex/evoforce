package com.silverignis.systems;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.silverignis.animation.AnimSet;
import com.silverignis.animation.FrameClip;
import com.silverignis.components.Caster;
import com.silverignis.components.Direction;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.components.ManaStats;
import com.silverignis.components.Stats;
import com.silverignis.components.Team;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.Battlefield;
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import com.silverignis.skills.Skill;
import com.silverignis.skills.StrikeConfig;
import com.silverignis.skills.SkillTargeting;
import com.silverignis.skills.CastInfo;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.ui.cards.CardEffect;
import com.silverignis.skills.elements.Element;
import com.silverignis.systems.combat.DamageSystem;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.status.MetabolizeStatus;
import com.silverignis.systems.combat.status.SapStatus;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.skills.effects.Effect;
import com.silverignis.systems.combat.StatusType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.systems.BattleTurns.Phase.*;
import static com.silverignis.systems.combat.Trigger.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleTurnsTest {
    private final Stats stats = new Stats(1, 1, 100, 1, 1);
    private final AnimSet idle = new AnimSet(new FrameClip(Array.with(new TextureRegion()), 7f, true));
    private final Player player = new Player(1, 1, Monster.BEASTKIN, idle, new Caster(Team.PLAYER), stats);
    private final Enemy enemy = new Enemy(5, 1, Monster.LICH, idle, stats);
    private final Encounter battle = Encounter.create(player, List.of(enemy), new ManaStats(10, 1f), null);
    private final BattleTurns turns = battle.turns();

    @Test void buildupSurvivesTimeAndPlanningUntilThreshold() {
        assertTrue(battle.tryBeginPlanning());
        pass();
        var statuses = enemy.getStatusContainer();
        var hits = new ArrayList<StatusType>();
        battle.listen(ON_DAMAGE_TAKEN, enemy, event -> hits.add(((DamageEvent) event.payload).sourceStatus));
        var ember = Effect.stacks(StatusType.COMBUSTION, 1);
        statuses.apply(ember.createStatus());
        statuses.apply(Effect.stacks(StatusType.FREEZE, 2).createStatus());
        for (int i = 0; i < 900; i++) statuses.tick();
        battle.mana().recover(5);
        assertTrue(battle.tryBeginPlanning());
        pass();
        assertTrue(hits.isEmpty());
        statuses.apply(ember.createStatus());
        assertEquals(List.of(StatusType.COMBUSTION), hits);
        assertFalse(statuses.has(StatusType.COMBUSTION));
        assertEquals(Battlefield.PanelType.FIRE, battle.battleState().battlefield.getPanel(enemy.getCol(), enemy.getRow()));
        statuses.apply(Effect.stacks(StatusType.FREEZE, 1).createStatus());
        assertTrue(statuses.has(StatusType.FROZEN));
    }

    @Test void cultivatePreviewsFirstHealingCastWithoutAdvancingProgress() throws ReflectiveOperationException {
        var growth = new Keywords.Cultivate(3);
        var constructor = Skill.class.getDeclaredConstructor(Skill.Builder.class);
        constructor.setAccessible(true);
        var fang = constructor.newInstance(Skill.builder().id("verdant_fang").shape(Skill.Shape.STRIKE)
            .element(Element.NATURE).condition(growth).shapeConfig(new StrikeConfig(2, 1).whenCultivated(3)).cooldownTurns(1));
        var vars = battle.skillVars();
        assertEquals(CardEffect.NONE, CardEffect.next(fang, battle, false, 0, true));
        assertFalse(growth.recordCast(vars, player, fang.getId()));
        assertEquals(CardEffect.NONE, CardEffect.queued(fang, 0, battle));
        assertEquals(3, battle.combat().planStrike(player, fang).dashCol());
        assertFalse(growth.recordCast(vars, player, fang.getId()));
        assertTrue(battle.tryBeginPlanning());
        pass();
        assertEquals(CardEffect.CULTIVATE, CardEffect.next(fang, battle, false, 0, true));
        assertEquals(CardEffect.CULTIVATE, CardEffect.next(fang, battle, true, 1, true));
        assertEquals(CardEffect.CULTIVATE, CardEffect.queued(fang, 1, battle));
        assertEquals(CardEffect.NONE, CardEffect.next(fang, battle, false, 0, false));
        assertFalse(growth.ready(vars, enemy, fang.getId()));
        assertFalse(growth.ready(vars, player, "other"));
        assertFalse(growth.ready(new SkillVars(), player, fang.getId()));
        assertEquals(4, battle.combat().planStrike(player, fang).dashCol());
        assertEquals(3, battle.combat().planStrike(enemy, fang).dashCol());
        assertEquals(2, vars.get(player, fang.getId(), "cultivate", 0));
        assertTrue(growth.recordCast(vars, player, fang.getId()));
        assertTrue(growth.ready(vars, player, fang.getId()));
    }

    @Test void strikeMarkLeadsTilesAndClearsOnInterruptionOrCast() throws ReflectiveOperationException {
        var constructor = Skill.class.getDeclaredConstructor(Skill.Builder.class);
        constructor.setAccessible(true);
        // An asset-free visual lets the headless test reach the actual cast.
        var strike = constructor.newInstance(Skill.builder().id("frost_trap").shape(Skill.Shape.STRIKE)
            .element(Element.NONE).shapeConfig(new StrikeConfig(2, 1)).cooldownTurns(1));
        var movement = new MovementSystem(battle.battleState(), new TriggerBus());
        movement.forceGridTeleport(player, 2, 1);
        enemy.getCaster().getDeck().add(strike);
        var ai = new com.silverignis.systems.ai.EnemyAi(enemy);
        var tiles = new ArrayList<Integer>();
        assertTrue(ai.strikeWarningProgress(0f) < 0f);
        ai.update(3f, battle.battleState(), movement, battle.combat());
        assertEquals(0f, ai.strikeWarningProgress(0f));
        ai.collectWarning((c, r, s) -> tiles.add(c));
        assertTrue(tiles.isEmpty());
        enemy.getActionController().stun(1);
        assertTrue(ai.cancelIfInvalid());
        assertTrue(ai.strikeWarningProgress(.5f) < 0f);
        enemy.getActionController().advance();
        ai.update(3f, battle.battleState(), movement, battle.combat());
        for (int tick = 1; tick <= 12; tick++) {
            ai.update(FixedStepClock.DT, battle.battleState(), movement, battle.combat());
            assertNull(enemy.getActionController().current());
            assertEquals((tick + .5f) / 13f, ai.strikeWarningProgress(.5f));
            ai.collectWarning((c, r, s) -> tiles.add(c));
            assertEquals(Math.max(0, tick - 6), tiles.size());
        }
        ai.update(FixedStepClock.DT, battle.battleState(), movement, battle.combat());
        assertTrue(ai.strikeWarningProgress(0f) < 0f);
        var action = enemy.getActionController().current();
        assertNotNull(action);
        for (int tick = 13; tick < 21; tick++) {
            battle.combat().update(FixedStepClock.DT);
            assertEquals(3, enemy.getCol());
            assertEquals(com.silverignis.components.Action.Phase.STARTUP, action.phase());
            enemy.getActionController().advance();
        }
        assertEquals(com.silverignis.components.Action.Phase.ACTIVE, action.phase());
    }

    @Test void secondStrikeStaysAdjacentAndReturnsToOriginalHome() {
        var movement = new MovementSystem(battle.battleState(), new TriggerBus());
        movement.forceGridTeleport(player, 2, 1);
        var config = new StrikeConfig(2, 1);
        var first = SkillTargeting.strike(config, 2, 1, 1, false,
            col -> battle.battleState().tilesOccupied(col, 1));
        assertTrue(movement.dash(player, first.dashCol(), first.row()));
        assertEquals(4, player.getCol());
        var next = SkillTargeting.strike(config, 4, 1, 1, false,
            col -> battle.battleState().tilesOccupied(col, 1));
        assertTrue(movement.dash(player, next.dashCol(), next.row()));
        assertTrue(next.hits(enemy.getCol(), enemy.getRow()));
        movement.returnHome(player);
        assertEquals(2, player.getCol());
    }

    @Test void announcedStrikeCannotTrackADodgeOrCrossANewBlocker() throws ReflectiveOperationException {
        var constructor = Skill.class.getDeclaredConstructor(Skill.Builder.class);
        constructor.setAccessible(true);
        var strike = constructor.newInstance(Skill.builder().id("wind_strike").shape(Skill.Shape.STRIKE)
            .element(Element.NONE).shapeConfig(new StrikeConfig(2, 1)).cooldownTurns(1));
        var movement = new MovementSystem(battle.battleState(), new TriggerBus());
        movement.forceGridTeleport(player, 3, 1);
        var warned = battle.combat().planStrike(enemy, strike);
        assertTrue(warned.hits(3, 1));
        movement.forceGridTeleport(player, 2, 1);
        var committed = CastInfo.DIRECT.withStrike(warned).onTurn(1).strike();
        assertFalse(committed.hits(2, 1));
        assertTrue(battle.combat().planStrike(enemy, strike).hits(2, 1));
        movement.forceGridTeleport(player, 4, 1);
        assertFalse(movement.dash(enemy, committed.dashCol(), committed.row()));
        assertEquals(5, enemy.getCol());
    }

    private Skill bolt() throws ReflectiveOperationException {
        // Skip the asset-backed visual validation in this headless fixture.
        var constructor = Skill.class.getDeclaredConstructor(Skill.Builder.class);
        constructor.setAccessible(true);
        return constructor.newInstance(Skill.builder().id("bolt").shape(Skill.Shape.BEAM)
            .element(Element.LIGHTNING).cooldownTurns(1));
    }

    @Test void lethalVenomStopsBasicBeforeSpawn() throws ReflectiveOperationException {
        assertTrue(battle.tryBeginPlanning());
        pass();
        var basic = bolt();
        player.getCaster().setBasicAttack(basic);
        var effects = player.getStatusContainer();
        effects.apply(Effect.stacks(StatusType.VENOM, 1).createStatus());
        player.getHealth().damage(player.getHealth().getCurrent() - 1);
        assertFalse(battle.combat().tryCast(player, null));
        assertTrue(effects.has(StatusType.VENOM));
        assertTrue(battle.combat().tryCast(player, basic));
        assertFalse(player.isAlive());
        assertFalse(battle.combat().hasActive());
    }

    @Test void loadingDoesNotSpendVenomAndLethalFirstCastStopsBurst() throws ReflectiveOperationException {
        assertTrue(battle.tryBeginPlanning());
        pass();
        var skill = bolt();
        var effects = player.getStatusContainer();
        effects.apply(Effect.stacks(StatusType.VENOM, 1).createStatus());
        player.getHealth().damage(player.getHealth().getCurrent() - 1);
        var casts = new ArrayList<Object>();
        battle.listen(ON_SKILL_RESOLVED, player, event -> casts.add(event.payload));
        var combat = battle.combat();
        combat.loadSkill(player, skill, SlotKey.X);
        combat.loadSkill(player, skill, SlotKey.Y);
        combat.resolveLoadedSkills(player);
        assertTrue(effects.has(StatusType.VENOM));
        combat.update(FixedStepClock.DT);
        assertEquals(List.of(skill), casts);
        assertFalse(player.isAlive());
        assertFalse(combat.hasPending(player));
        assertFalse(combat.hasActive());
    }

    @Test void frostbiteOnlyChargesSuccessfulStepsAndOutboundDashes() {
        var bus = new TriggerBus();
        var movement = new MovementSystem(battle.battleState(), bus);
        var effects = player.getStatusContainer();
        effects.bind(new StatusContext(player, new DamageSystem(bus), bus, battle.battleState().battlefield, turns));
        effects.apply(Effect.stacks(StatusType.FROSTBITE, 3).createStatus());
        effects.apply(Effect.apply(StatusType.GRAVITY).createStatus());
        assertFalse(movement.tryGridStep(player, Direction.RIGHT));
        movement.applyDisplacement(player, 1, Direction.LEFT);
        assertFalse(movement.tryGridStep(player, Direction.LEFT));
        assertTrue(movement.dash(player, 0, 1));
        assertEquals(3, effects.get(StatusType.FROSTBITE).stacks());
        assertTrue(movement.dash(player, 3, 1));
        movement.returnHome(player);
        assertEquals(0, player.getCol());
        assertEquals(2, effects.get(StatusType.FROSTBITE).stacks());
        assertTrue(movement.tryGridStep(player, Direction.RIGHT));
        assertEquals(1, effects.get(StatusType.FROSTBITE).stacks());
    }

    @Test void conductiveDischargesOnceOnTheNextStatusTick() throws ReflectiveOperationException {
        var lightning = bolt();
        var bus = new TriggerBus();
        var damage = new DamageSystem(bus);
        var field = battle.battleState().battlefield;
        var statuses = enemy.getStatusContainer();
        statuses.bind(new StatusContext(enemy, damage, bus, field, turns));
        var procs = new ArrayList<StatusType>();
        bus.subscribe(ON_DAMAGE_TAKEN, enemy, event -> {
            var hit = (DamageEvent) event.payload;
            if (hit.sourceStatus != null) procs.add(hit.sourceStatus);
        });
        statuses.apply(Effect.apply(StatusType.CONDUCTIVE).createStatus());
        damage.apply(new DamageEvent(player, enemy, 5, DamageEvent.Source.SKILL, null));
        statuses.tick();
        assertTrue(statuses.has(StatusType.CONDUCTIVE));
        for (int i = 0; i < 2; i++)
            damage.apply(new DamageEvent(player, enemy, 5, DamageEvent.Source.SKILL, lightning));
        assertTrue(procs.isEmpty());
        statuses.tick();
        statuses.tick();
        assertEquals(List.of(StatusType.CONDUCTIVE), procs);
        assertFalse(statuses.has(StatusType.CONDUCTIVE));
        assertEquals(Battlefield.PanelType.LIGHTNING, field.getPanel(enemy.getCol(), enemy.getRow()));
    }

    @Test void miasmaCountsDistinctHarmfulEffectsAndDealsItsLastTickBeforeRemoval() {
        assertTrue(battle.tryBeginPlanning());
        pass();
        var effects = enemy.getStatusContainer();
        effects.apply(Effect.turns(StatusType.MIASMA, 2).createStatus());
        effects.apply(Effect.turns(StatusType.MAGIC_UP, 3).createStatus());
        effects.apply(Effect.stacks(StatusType.POISON, 5).createStatus());
        effects.apply(Effect.stacks(StatusType.BURN, 3).createStatus());
        int hp = enemy.getHealth().getCurrent();
        battle.mana().recover(5);
        assertTrue(battle.tryBeginPlanning());
        // 12 base damage against 1 defense.
        assertEquals(hp - 11, enemy.getHealth().getCurrent());
        assertEquals(1, effects.get(StatusType.MIASMA).stacks());
        pass();
        effects.remove(StatusType.POISON);
        effects.remove(StatusType.BURN);
        battle.mana().recover(5);
        assertTrue(battle.tryBeginPlanning());
        assertEquals(hp - 15, enemy.getHealth().getCurrent());
        assertFalse(effects.has(StatusType.MIASMA));
    }

    @Test void lethalMiasmaResolvesForBothTeamsWithoutOpeningAnotherHand() {
        assertTrue(battle.tryBeginPlanning());
        pass();
        var rot = Effect.turns(StatusType.MIASMA, 2);
        player.getStatusContainer().apply(rot.createStatus());
        enemy.getStatusContainer().apply(rot.createStatus());
        player.getHealth().damage(player.getHealth().getCurrent() - 4);
        enemy.getHealth().damage(enemy.getHealth().getCurrent() - 4);
        battle.mana().recover(5);
        assertFalse(battle.tryBeginPlanning());
        assertEquals(FINISHED, turns.phase());
        assertEquals(1, turns.number());
        assertFalse(enemy.isAlive());
        assertEquals(Encounter.Outcome.DEFEAT, battle.outcome());
    }

    @Test void regenKeepsHalfSecondProgressAndBurnHalvesHealingUntilConsumed() {
        var effects = player.getStatusContainer();
        var hp = player.getHealth();
        hp.damage(60);
        int before = hp.getCurrent();
        effects.apply(Effect.stacks(StatusType.BURN, 1).createStatus());
        effects.apply(Effect.regen(1, 6).createStatus());
        for (int i = 0; i < 29; i++) effects.tick();
        assertEquals(before, hp.getCurrent());
        effects.apply(Effect.regen(7, 6).createStatus());
        effects.tick();
        assertEquals(before + 3, hp.getCurrent());
        assertEquals(7, effects.get(StatusType.REGEN).stacks());
        for (int i = 30; i < 60; i++) effects.tick();
        assertFalse(effects.has(StatusType.BURN));
        int afterBurn = hp.getCurrent();
        for (int i = 60; i < 240; i++) effects.tick();
        assertEquals(afterBurn + 36, hp.getCurrent());
        assertFalse(effects.has(StatusType.REGEN));
    }

    @Test void strongerRegenKeepsItsOwnHealingWhenQueued() {
        var effects = player.getStatusContainer();
        var hp = player.getHealth();
        hp.damage(30);
        int before = hp.getCurrent();
        effects.apply(Effect.regen(1, 6).createStatus());
        effects.apply(Effect.regen(1, 10).createStatus());
        for (int i = 0; i < 30; i++) effects.tick();
        assertEquals(before + 6, hp.getCurrent());
        for (int i = 0; i < 30; i++) effects.tick();
        assertEquals(before + 16, hp.getCurrent());
    }

    @Test void sapPreservesRecipientsAndPulseAcrossApplications() {
        var effects = player.getStatusContainer();
        player.getHealth().damage(30);
        enemy.getHealth().damage(30);
        int start = enemy.getHealth().getCurrent();
        effects.apply(new SapStatus(1, enemy, battle.mana()));
        for (int i = 0; i < 59; i++) effects.tick();
        effects.apply(new SapStatus(1, player, battle.mana()));
        effects.tick();
        assertEquals(start + 15, enemy.getHealth().getCurrent());
        assertEquals(start, player.getHealth().getCurrent());
        assertEquals(9, battle.mana().getCurrent());
        for (int i = 0; i < 60; i++) effects.tick();
        assertEquals(start + 15, player.getHealth().getCurrent());
        assertEquals(8, battle.mana().getCurrent());
        assertFalse(effects.has(StatusType.SAP));
    }

    @Test void metabolizeSpendsAtFullManaAndPreservesPartialProgress() {
        var effects = player.getStatusContainer();
        effects.apply(new MetabolizeStatus(1, battle.mana()));
        for (int i = 0; i < 59; i++) effects.tick();
        effects.apply(new MetabolizeStatus(1, battle.mana()));
        effects.tick();
        assertEquals(1, effects.get(StatusType.METABOLIZE).stacks());
        battle.mana().drainAll();
        for (int i = 0; i < 60; i++) effects.tick();
        assertEquals(1, battle.mana().getCurrent());
        assertFalse(effects.has(StatusType.METABOLIZE));
    }

    private void pass() {
        assertTrue(battle.staging().cancel());
        battle.beginCombat();
    }

    @Test
    void initialEntryPassAndEmptyCommitAdvanceOnlyOnAcceptedEntry() {
        var log = new ArrayList<String>();
        for (Trigger trigger : List.of(ON_TURN_START, ON_TURN_END, ON_COMBAT_PHASE_START)) {
            battle.listen(trigger, player, event -> log.add(event.trigger + " " + event.payload));
        }
        assertTrue(battle.tryBeginPlanning());
        assertEquals(PLANNING, turns.phase());
        var draft = battle.staging();
        assertFalse(battle.tryBeginPlanning());
        assertSame(draft, battle.staging());
        assertThrows(IllegalStateException.class, battle::beginCombat);
        pass();
        assertEquals(COMBAT, turns.phase());
        assertEquals(1, turns.number());
        assertThrows(IllegalStateException.class, battle::beginCombat);
        battle.mana().recover(4);
        assertFalse(battle.tryBeginPlanning());
        battle.mana().recover(1);
        assertTrue(battle.tryBeginPlanning());
        assertEquals(2, turns.number());
        assertTrue(battle.staging().commit());
        battle.tick(FixedStepClock.DT);
        assertEquals(0f, battle.mana().getCurrent());
        battle.beginCombat();
        assertEquals(2, turns.number());
        assertEquals(List.of("ON_TURN_START 1", "ON_COMBAT_PHASE_START 1",
            "ON_TURN_END 1", "ON_TURN_START 2", "ON_COMBAT_PHASE_START 2"), log);
    }

    @Test
    void startHooksPrecedeBudgetCaptureAndCannotReenter() {
        battle.listen(ON_TURN_START, player, event -> {
            assertFalse(battle.tryBeginPlanning());
            battle.mana().trySpend(2);
        });
        assertTrue(battle.tryBeginPlanning());
        assertEquals(8f, battle.staging().available());
        pass();
        battle.mana().recover(5);
        battle.listen(ON_TURN_END, player, event -> assertFalse(battle.tryBeginPlanning()));
        assertTrue(battle.tryBeginPlanning());
        assertEquals(3f, battle.staging().available());
    }

    @Test
    void lethalEndResolvesWholeRosterBeforeSkippingNextDrawAndFinishingFade() {
        assertTrue(battle.tryBeginPlanning());
        pass();
        battle.mana().recover(5);
        var order = new ArrayList<Team>();
        battle.listen(ON_TURN_END, player, event -> {
            order.add(Team.PLAYER);
            enemy.getHealth().damage(100);
            enemy.getAnimController().enterDeath();
        });
        battle.listen(ON_TURN_END, enemy, event -> order.add(Team.ENEMY));
        assertFalse(battle.tryBeginPlanning());
        assertEquals(List.of(Team.PLAYER, Team.ENEMY), order);
        assertEquals(1, turns.number());
        assertEquals(FINISHED, turns.phase());
        assertThrows(IllegalStateException.class, battle::staging);
        assertEquals(Encounter.Outcome.ONGOING, battle.outcome());
        for (int i = 0; i < 120; i++) battle.tick(FixedStepClock.DT);
        assertEquals(Encounter.Outcome.VICTORY, battle.outcome());
        assertEquals(5f, battle.mana().getCurrent());
    }

    @Test
    void durationConsumptionFollowsAllReactionsAndPrecedesStartListeners() {
        assertTrue(battle.tryBeginPlanning());
        pass();
        var buff = Effect.turns(StatusType.POWER_UP, 3);
        var allyBuff = player.getStatusContainer().apply(buff.createStatus());
        var enemyBuff = enemy.getStatusContainer().apply(buff.createStatus());
        battle.listen(ON_TURN_END, player, event -> enemy.getStatusContainer().apply(buff.createStatus()));
        battle.listen(ON_TURN_END, enemy, event -> assertEquals(3, allyBuff.stacks()));
        battle.listen(ON_TURN_START, player, event -> assertEquals(2, allyBuff.stacks()));
        battle.mana().recover(5);
        assertTrue(battle.tryBeginPlanning());
        assertEquals(3, enemyBuff.stacks());
        pass();
        assertEquals(2, allyBuff.stacks());
    }

    @Test
    void lethalStartSkipsDrawAndDefeatTakesPriority() {
        battle.listen(ON_TURN_START, player, event -> player.getHealth().damage(100));
        battle.listen(ON_TURN_START, enemy, event -> enemy.getHealth().damage(100));
        assertFalse(battle.tryBeginPlanning());
        assertEquals(FINISHED, turns.phase());
        assertEquals(Encounter.Outcome.DEFEAT, battle.outcome());
        assertThrows(IllegalStateException.class, battle::staging);
    }
}
