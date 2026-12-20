package com.silverignis.skills.catalog;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.silverignis.animation.AnimSet;
import com.silverignis.animation.FrameClip;
import com.silverignis.components.*;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import com.silverignis.skills.*;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.instances.BeamInstance;
import com.silverignis.skills.instances.ZoneInstance;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.combat.status.ShieldStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.silverignis.systems.FixedStepClock.DT;
import static com.silverignis.systems.combat.StatusType.FROZEN;
import static org.junit.jupiter.api.Assertions.*;

class FrostTrapTest {
    private final Stats stats = new Stats(1, 1, 100, 0, 1);
    private final AnimSet idle = new AnimSet(new FrameClip(Array.with(new TextureRegion()), 7f, true));
    private final Player player = new Player(3, 1, Monster.BEASTKIN, idle, new Caster(Team.PLAYER), stats);
    private final Enemy enemy = new Enemy(4, 1, Monster.LICH, idle, stats);
    private final Encounter battle = Encounter.create(player, List.of(enemy), new ManaStats(10, 1f), null);
    private final ActionController actions = enemy.getActionController();

    // Skip only icon loading. Use the catalog tuning and real combat loop without AI or terrain.
    private Skill skill(Skill.Builder builder) throws ReflectiveOperationException {
        var constructor = Skill.class.getDeclaredConstructor(Skill.Builder.class);
        constructor.setAccessible(true);
        return constructor.newInstance(builder);
    }

    private void place() throws ReflectiveOperationException {
        battle.combat().spawn(new ZoneInstance(skill(FrostTrap.builder()), player));
    }

    private void ticks(int count) {
        for (int i = 0; i < count; i++) {
            enemy.getGridMovement().update(DT);
            battle.combat().tickStatuses();
            battle.combat().update(DT);
            actions.advance();
            player.getActionController().advance();
        }
    }

    @Test void singleContactFreezesOnceAndInterruptsWindup() throws Exception {
        place();
        var windup = actions.begin(new FrameData(13, 42, 7));
        int hp = enemy.getHealth().getCurrent();
        ticks(8);
        assertFalse(windup.interrupted());
        ticks(1);
        assertTrue(windup.interrupted());
        assertTrue(actions.inHitstop());
        assertEquals(6, actions.remainingHitstun());
        ticks(2);
        assertFalse(actions.inHitstop());
        ticks(177);
        assertTrue(enemy.getStatusContainer().has(FROZEN));
        ticks(1);
        assertTrue(enemy.canStartCast());
        ticks(150);
        assertFalse(enemy.getStatusContainer().has(FROZEN));
        assertEquals(hp - 5, enemy.getHealth().getCurrent());
    }

    @Test void activeBeamStopsDealingDamage() throws Exception {
        // Reuse the asset-free visual with a real beam action and tick schedule.
        Skill beam = skill(Skill.builder().id("frost_trap").shape(Skill.Shape.BEAM)
            .element(com.silverignis.skills.elements.Element.ICE).effect(Effect.damage(60)));
        var instance = new BeamInstance(beam, enemy);
        var action = actions.begin(beam.getFrames());
        instance.setAction(action);
        battle.combat().spawn(instance);
        ticks(13);
        int hp = player.getHealth().getCurrent();
        place();
        ticks(9);
        assertTrue(action.interrupted());
        int after = player.getHealth().getCurrent();
        assertTrue(after < hp);
        ticks(42);
        assertEquals(after, player.getHealth().getCurrent());
    }

    @Test void dodgeDoesNotConsumeTrapUntilFirstHittableTick() throws Exception {
        enemy.getGridMovement().teleportTo(5, 1);
        place();
        ticks(12);
        enemy.getGridMovement().stepTo(4, 1);
        ticks(3);
        assertFalse(actions.isStunned());
        ticks(1);
        assertTrue(actions.isStunned());
    }

    @Test void bypassesHeldGuard() throws Exception {
        assertBypassesGuard(false);
    }

    @Test void bypassesParryWindow() throws Exception {
        assertBypassesGuard(true);
    }

    private void assertBypassesGuard(boolean parry) throws Exception {
        int hp = enemy.getHealth().getCurrent();
        assertTrue(actions.raiseGuard(parry));
        place();
        ticks(9);
        assertEquals(hp - 5, enemy.getHealth().getCurrent());
        assertTrue(enemy.getStatusContainer().has(FROZEN));
        assertFalse(actions.isGuarding());
        assertTrue(actions.isStunned());
    }

    @Test void shieldStillAbsorbsDuringParryWindow() throws Exception {
        assertTrue(actions.raiseGuard(true));
        assertShieldAbsorbs();
        assertTrue(actions.isGuarding());
    }

    @Test void shieldConsumesEvenWithoutDamage() throws Exception {
        assertShieldAbsorbs();
    }

    private void assertShieldAbsorbs() throws Exception {
        int hp = enemy.getHealth().getCurrent();
        var shield = new ShieldStatus();
        enemy.getStatusContainer().apply(shield);
        place();
        ticks(9);
        assertTrue(shield.isExpired());
        assertEquals(hp, enemy.getHealth().getCurrent());
        assertFalse(actions.isStunned());
        assertSpent();
    }

    private void assertSpent() {
        ticks(25);
        assertFalse(enemy.getStatusContainer().has(FROZEN));
        assertFalse(battle.combat().hasActive());
    }

    @Test void acceptsContactOnLastArmedTick() throws Exception {
        enemy.getGridMovement().teleportTo(5, 1);
        place();
        ticks(8 + 299);
        enemy.getGridMovement().teleportTo(4, 1);
        ticks(1);
        assertTrue(actions.isStunned());
    }

    @Test void expiresAfterExactlyFiveSeconds() throws Exception {
        enemy.getGridMovement().teleportTo(5, 1);
        place();
        ticks(8 + 300);
        enemy.getGridMovement().teleportTo(4, 1);
        assertSpent();
    }

    @Test void periodicZonesKeepTicking() throws Exception {
        var zone = skill(FrostTrap.builder().shapeConfig(new ZoneConfig(false, 3f, .33f)).hit(0, 0));
        battle.combat().spawn(new ZoneInstance(zone, player));
        int hp = enemy.getHealth().getCurrent();
        ticks(9 + 19);
        assertEquals(hp, enemy.getHealth().getCurrent());
        ticks(21);
        assertEquals(hp - 10, enemy.getHealth().getCurrent());
    }
}
