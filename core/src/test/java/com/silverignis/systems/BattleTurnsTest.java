package com.silverignis.systems;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.silverignis.animation.AnimSet;
import com.silverignis.animation.FrameClip;
import com.silverignis.components.Caster;
import com.silverignis.components.ManaStats;
import com.silverignis.components.Stats;
import com.silverignis.components.Team;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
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
