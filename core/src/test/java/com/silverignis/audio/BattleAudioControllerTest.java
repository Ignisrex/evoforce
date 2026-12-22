package com.silverignis.audio;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.silverignis.animation.AnimSet;
import com.silverignis.animation.FrameClip;
import com.silverignis.components.Caster;
import com.silverignis.components.ManaPool;
import com.silverignis.components.ManaStats;
import com.silverignis.components.Stats;
import com.silverignis.components.Team;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.combat.DamageSystem;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.status.ShieldStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.audio.SoundCue.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleAudioControllerTest {
    private final List<SoundCue> heard = new ArrayList<>();
    private final BattleAudioController audio = new BattleAudioController(
        (cue, volumeScale, pitchScale) -> heard.add(cue));
    private final ManaPool mana = new ManaPool(new ManaStats(10, 2f));

    private long currentTick;

    private void tick(int hp) { frame(false, hp, 0); }

    private void frame(boolean pending, int hp, int breaks) {
        audio.beginTick(++currentTick);
        audio.tick(mana, pending, hp, 100, breaks);
        audio.resolve();
    }

    private Encounter encounter;
    private Player player;
    private Enemy enemy;

    private DamageSystem attachBattle() throws ReflectiveOperationException {
        var stats = new Stats(1, 1, 100, 1, 1);
        var idle = new AnimSet(new FrameClip(Array.with(new TextureRegion()), 7f, true));
        player = new Player(1, 1, Monster.BEASTKIN, idle, new Caster(Team.PLAYER), stats);
        enemy = new Enemy(6, 1, Monster.LICH, idle, stats);
        encounter = Encounter.create(player, List.of(enemy), new ManaStats(10, 1f), null);
        audio.attach(encounter);
        var field = Encounter.class.getDeclaredField("damageSystem");
        field.setAccessible(true);
        return (DamageSystem) field.get(encounter);
    }

    @Test void hpLossQueuesOneCuePerTargetAndIgnoresAbsorbedHits() throws ReflectiveOperationException {
        var damage = attachBattle();

        audio.beginTick(1);
        player.getStatusContainer().apply(new ShieldStatus());
        assertFalse(damage.apply(new DamageEvent(enemy, player, 3, DamageEvent.Source.SKILL, null)));
        damage.apply(new DamageEvent(player, enemy, 3, DamageEvent.Source.SKILL, null));
        damage.apply(new DamageEvent(enemy, player, 3, DamageEvent.Source.SKILL, null));
        assertTrue(heard.isEmpty());
        audio.resolve();
        assertEquals(List.of(ENEMY_DAMAGED, PLAYER_DAMAGED), heard);

        audio.beginTick(2);
        damage.apply(DamageEvent.fromStatus(enemy, 1, StatusType.BURN));
        audio.resolve();
        assertEquals(List.of(ENEMY_DAMAGED, PLAYER_DAMAGED, ENEMY_DOT), heard);
    }

    @Test void lethalHitKeepsConfirmationThenDeathUntilVictory() throws ReflectiveOperationException {
        var damage = attachBattle();
        damage.apply(new DamageEvent(player, enemy, 10000, DamageEvent.Source.SKILL, null));
        assertTrue(enemy.isDying());
        assertTrue(heard.isEmpty());
        audio.present(encounter);
        assertEquals(List.of(ENEMY_DAMAGED, ENEMY_DEATH), heard);
        audio.victory(true);
        audio.resolve();
        assertEquals(2, heard.size());
    }

    @Test void burnsAndPoisonUseDirectionalPulsesButReactiveDamageStaysDirect() throws ReflectiveOperationException {
        var damage = attachBattle();
        damage.apply(DamageEvent.fromStatus(player, 2, StatusType.BURN));
        damage.apply(DamageEvent.fromStatus(enemy, 2, StatusType.POISON));
        damage.apply(DamageEvent.fromStatus(player, 2, StatusType.FROSTBITE));
        audio.resolve();
        assertEquals(List.of(PLAYER_DOT, ENEMY_DOT, PLAYER_DAMAGED), heard);
    }

    @Test void combatStartsAfterPlanningAndStrikeOnlySoundsOnAppearance() throws ReflectiveOperationException {
        attachBattle();
        assertTrue(encounter.tryBeginPlanning());
        assertTrue(encounter.staging().cancel());
        encounter.beginCombat();
        audio.beginCombat(encounter);
        audio.observeStrike(enemy, true);
        audio.resolve();
        audio.observeStrike(enemy, true);
        audio.resolve();
        assertEquals(List.of(COMBAT_RESUME, STRIKE_WARNING), heard);
        audio.observeStrike(enemy, false);
        audio.observeStrike(enemy, true);
        audio.resolve();
        assertEquals(List.of(COMBAT_RESUME, STRIKE_WARNING, STRIKE_WARNING), heard);
    }

    @Test void readinessOnlyOncePerThresholdAndTurn() {
        audio.beginCombat(mana);
        tick(100);
        mana.drainAll();
        audio.beginCombat(mana);
        mana.recover(4);
        tick(100);
        mana.recover(1);
        frame(true, 100, 0);
        assertTrue(heard.isEmpty());
        tick(100);
        mana.trySpend(1);
        tick(100);
        mana.recover(1);
        tick(100);
        mana.recover(5);
        tick(100);
        tick(100);
        assertEquals(List.of(MANA_READY, MANA_FULL), heard);
    }

    @Test void debtAndBurstDelayReadyThenFullWins() {
        mana.commitStaged(12);
        audio.beginCombat(mana);
        mana.recover(6);
        tick(100);
        mana.recover(6);
        frame(true, 100, 0);
        assertTrue(heard.isEmpty());
        tick(100);
        assertEquals(List.of(MANA_FULL), heard);
    }

    @Test void warningHysteresisAndDeath() {
        audio.beginCombat(mana);
        for (int hp : new int[]{31, 30, 31, 30, 15, 20, 15, 21, 15, 36, 30, 0}) tick(hp);
        assertEquals(List.of(HEALTH_LOW, HEALTH_CRITICAL, HEALTH_CRITICAL, HEALTH_LOW), heard);
    }

    @Test void remindersUseCombatTicksAcrossTurns() {
        audio.beginCombat(mana);
        tick(30);
        for (int i = 1; i < 480; i++) tick(30);
        audio.beginCombat(mana);
        assertEquals(List.of(HEALTH_LOW), heard);
        tick(30);
        tick(15);
        for (int i = 1; i < 240; i++) tick(15);
        assertEquals(3, heard.size());
        tick(15);
        assertEquals(List.of(HEALTH_LOW, HEALTH_LOW, HEALTH_CRITICAL, HEALTH_CRITICAL), heard);
    }

    @Test void exhaustionOnlyOncePerBreak() {
        audio.beginCombat(mana);
        for (int breaks : new int[]{0, 1, 1, 1, 2}) frame(false, 100, breaks);
        assertEquals(List.of(GUARD_BREAK, GUARD_BREAK), heard);
    }

    @Test void requestsWaitForPresentationAndFlushOnlyOnce() {
        audio.beginTick(100);
        audio.guardRaised();
        audio.burstLoaded();
        assertTrue(heard.isEmpty());
        audio.resolve();
        audio.resolve();
        assertEquals(List.of(GUARD_RAISE, BURST_LOAD), heard);
    }

    @Test void catchUpTicksResolveTogether() {
        mana.drainAll();
        audio.beginCombat(mana);
        audio.beginTick(100);
        mana.recover(5);
        audio.tick(mana, false, 30, 100, 0);
        audio.beginTick(101);
        audio.burstReleased();
        mana.recover(5);
        audio.tick(mana, false, 15, 100, 0);
        assertTrue(heard.isEmpty());
        audio.resolve();
        assertEquals(List.of(BURST_RELEASE, HEALTH_CRITICAL, MANA_FULL), heard);
    }

    @Test void planningDropsBothReadinessCuesButPreservesFinalTickFeedback() {
        for (int charge : new int[]{5, 10}) {
            mana.drainAll();
            audio.beginCombat(mana);
            audio.beginTick(++currentTick);
            mana.recover(charge);
            audio.tick(mana, false, 30, 100, 1);
            audio.enterPlanning();
            assertEquals(List.of(GUARD_BREAK, HEALTH_LOW), heard);
            audio.resolve();
            assertEquals(List.of(GUARD_BREAK, HEALTH_LOW), heard);
        }
    }

    @Test void defeatImmediatelyReplacesPendingFeedback() {
        audio.guardRaised();
        audio.defeat();
        assertEquals(List.of(DEFEAT), heard);
        audio.resolve();
        assertEquals(List.of(DEFEAT), heard);
    }

    @Test void victoryImmediatelyReplacesPendingFeedback() {
        audio.burstReleased();
        audio.victory(false);
        assertEquals(List.of(VICTORY), heard);
        audio.resolve();
        assertEquals(List.of(VICTORY), heard);
    }

    @Test void victoryWithRewardsLeavesRoomForTheReveal() {
        audio.burstReleased();
        audio.victory(true);
        audio.resolve();
        assertTrue(heard.isEmpty());
    }
}
