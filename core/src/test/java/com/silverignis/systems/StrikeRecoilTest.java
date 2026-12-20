package com.silverignis.systems;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.silverignis.animation.AnimSet;
import com.silverignis.animation.AnimState;
import com.silverignis.animation.FrameClip;
import com.silverignis.components.*;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import com.silverignis.skills.FrameData;
import com.silverignis.skills.HitData;
import com.silverignis.systems.combat.status.FrostbiteStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.silverignis.systems.FixedStepClock.DT;
import static org.junit.jupiter.api.Assertions.*;

class StrikeRecoilTest {
    private static final float EPS = 0.0001f;
    private final Stats stats = new Stats(1, 1, 100, 1, 1);
    private final AnimSet idle = new AnimSet(new FrameClip(Array.with(new TextureRegion()), 7f, true));
    private final Player player = new Player(1, 1, Monster.BEASTKIN, idle, new Caster(Team.PLAYER), stats);
    private final Enemy enemy = new Enemy(6, 1, Monster.LICH, idle, stats);
    private final Encounter battle = Encounter.create(player, List.of(enemy), new ManaStats(10, 1f), null);
    private final ActionController actions = player.getActionController();
    private MovementSystem movement;

    @BeforeEach void start() throws ReflectiveOperationException {
        assertTrue(battle.tryBeginPlanning());
        assertTrue(battle.staging().cancel());
        battle.beginCombat();
        // Exercise the encounter's actual dash and settlement without constructing GPU skill assets.
        var field = Encounter.class.getDeclaredField("movementSystem");
        field.setAccessible(true);
        movement = (MovementSystem) field.get(battle);
    }

    private void ticks(int count) {
        for (int i = 0; i < count; i++) battle.tick(DT);
    }

    private void dash(int age) {
        actions.begin(new FrameData(8, 12, 6));
        assertTrue(movement.dash(player, 4, 1));
        ticks(age);
    }

    private void hit(int stun, int stop, boolean repeat) {
        battle.combat().registerHit(enemy, player, new HitData(stun, stop, false), Action.FREE, repeat);
    }

    private void checkInterruption(Action.Phase phase) {
        var action = actions.current();
        assertEquals(phase, action.phase());
        player.getAnimController().enterHurt();
        hit(11, 15, false);
        assertTrue(action.interrupted());
        for (int i = 0; i < 15; i++) {
            ticks(1);
            assertSame(player, battle.battleState().combatantAt(4, 1));
            assertNull(battle.battleState().combatantAt(1, 1));
            assertEquals(4f, player.getVisualCol(DT / 2));
            assertEquals(AnimState.HURT, player.getAnimController().getState());
            assertEquals(11, actions.remainingHitstun());
            if (i == 0) {
                assertNotEquals(0, actions.hitShake());
                assertTrue(player.getAnimController().hurtFlash() > 0);
            }
        }
        assertFalse(actions.inHitstop());
        for (int i = 1; i <= 5; i++) {
            ticks(1);
            assertSame(player, battle.battleState().combatantAt(1, 1));
            assertNull(battle.battleState().combatantAt(4, 1));
            assertEquals(1f, player.getGridMovement().stepProgress());
            for (int sub = 0; sub <= 4; sub++) {
                float lag = sub / 4f;
                float rest = 1f - (i - lag) / 5f;
                assertEquals(1f + 3f * rest * rest, player.getVisualCol(DT * lag), EPS);
            }
        }
        assertEquals(6, actions.remainingHitstun());
        ticks(6);
        assertTrue(battle.tryMove(player, Direction.RIGHT));
    }

    @Test void interruptStartup() {
        dash(1);
        checkInterruption(Action.Phase.STARTUP);
    }

    @Test void interruptActive() {
        dash(8);
        checkInterruption(Action.Phase.ACTIVE);
    }

    @Test void interruptRecovery() {
        dash(20);
        checkInterruption(Action.Phase.RECOVERY);
    }

    @Test void interruptFollowUpReturnsToFirstAnchor() {
        dash(20);
        actions.begin(new FrameData(9, 1, 12));
        ticks(1);
        assertEquals(4, player.getCol());
        checkInterruption(Action.Phase.STARTUP);
    }

    @Test void normalChainStaysForwardUntilSettlement() {
        dash(20);
        actions.begin(new FrameData(8, 12, 6));
        assertTrue(movement.dash(player, 5, 1));
        ticks(26);
        assertEquals(5, player.getCol());
        ticks(1);
        assertEquals(1, player.getCol());
        assertEquals(1f, player.getVisualCol(DT));
    }

    @Test void beamRepeatsPauseAndResumeWithoutResetOrMoveEvents() {
        dash(1);
        var frost = new FrostbiteStatus(2);
        player.getStatusContainer().apply(frost);
        for (int part = 0; part < 3; part++) {
            float before = player.getVisualCol();
            hit(27, 5, part > 0);
            for (int i = 0; i < 5; i++) {
                ticks(1);
                assertEquals(before, player.getVisualCol(DT), EPS);
                assertEquals(before, player.getVisualCol(), EPS);
                assertEquals(part == 0 ? 4 : 1, player.getCol());
            }
            ticks(2);
            assertEquals(new float[]{2.08f, 1.12f, 1f}[part], player.getVisualCol(), EPS);
        }
        assertEquals(2, frost.stacks());
    }

    @Test void stackedHitstopRetainsImpactTileUntilLastStopExpires() {
        dash(1);
        hit(11, 5, false);
        ticks(3);
        hit(11, 8, false);
        ticks(8);
        assertEquals(4, player.getCol());
        ticks(1);
        assertEquals(1, player.getCol());
    }

    @Test void shortStunLimitsRecoilAndAddsNoLockout() {
        dash(1);
        hit(3, 2, false);
        ticks(5);
        assertEquals(1f, player.getVisualCol());
        assertTrue(actions.isNeutral());
        assertTrue(battle.tryMove(player, Direction.RIGHT));
    }

    @Test void maximumDecayStillLeavesEnoughTimeToSettle() {
        dash(1);
        for (int i = 0; i < 11; i++) hit(1, 0, false);
        hit(11, 8, false);
        assertEquals(6, actions.remainingHitstun());
        ticks(13);
        assertEquals(1f, player.getVisualCol());
        assertEquals(1, actions.remainingHitstun());
    }

    @Test void ordinaryStepStillGlidesDuringHitstop() {
        assertTrue(battle.tryMove(player, Direction.RIGHT));
        ticks(4);
        hit(11, 8, false);
        ticks(3);
        assertEquals(2f, player.getVisualCol(), EPS);
        assertEquals(2, player.getCol());
    }

    @Test void enemyReturnsInOppositeDirectionWithoutDodgeFrames() {
        enemy.getActionController().begin(new FrameData(8, 12, 6));
        assertTrue(movement.dash(enemy, 4, 1));
        ticks(1);
        battle.combat().registerHit(player, enemy, new HitData(16, 5, false), Action.FREE, false);
        ticks(5);
        assertSame(enemy, battle.battleState().combatantAt(4, 1));
        ticks(1);
        assertSame(enemy, battle.battleState().combatantAt(6, 1));
        assertEquals(4.72f, enemy.getVisualCol(), EPS);
        ticks(4);
        assertEquals(6f, enemy.getVisualCol());
    }

    @Test void displacementInOwnTerritoryCancelsPendingReturn() {
        actions.begin(new FrameData(8, 12, 6));
        assertTrue(movement.dash(player, 3, 1));
        hit(11, 5, false);
        ticks(2);
        movement.applyDisplacement(player, 1, Direction.LEFT);
        ticks(15);
        assertEquals(2, player.getCol());
        assertEquals(2f, player.getVisualCol());
    }

    @Test void displacementOverridesRecoil() {
        dash(1);
        hit(11, 2, false);
        ticks(3);
        movement.applyDisplacement(player, 1, Direction.UP);
        ticks(6);
        assertEquals(1f, player.getVisualCol());
        assertEquals(2f, player.getVisualRow());
    }

    @Test void deathAtImpactDiscardsReturn() {
        dash(1);
        hit(11, 5, false);
        player.getHealth().damage(10000);
        player.getAnimController().enterDeath();
        ticks(7);
        assertEquals(AnimState.DEATH, player.getAnimController().getState());
        assertEquals(4f, player.getVisualCol());
    }
}
