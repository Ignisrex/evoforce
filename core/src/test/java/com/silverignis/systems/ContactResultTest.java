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
import com.silverignis.systems.combat.ContactResult;
import com.silverignis.systems.combat.DamageSystem;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.event.DamageEvent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContactResultTest {
    private final Stats stats = new Stats(1, 1, 100, 1, 1);
    private final AnimSet idle = new AnimSet(new FrameClip(Array.with(new TextureRegion()), 7f, true));
    private final Player player = new Player(1, 1, Monster.BEASTKIN, idle, new Caster(Team.PLAYER), stats);
    private final Enemy enemy = new Enemy(6, 1, Monster.LICH, idle, stats);
    private final Encounter battle = Encounter.create(player, List.of(enemy), new ManaStats(10, 1f), null);
    private final ActionController actions = player.getActionController();
    private final TriggerBus bus = new TriggerBus();
    private final DamageSystem damage = new DamageSystem(bus);

    private ContactResult resolve(int amount) {
        return damage.resolve(new DamageEvent(player, enemy, amount, DamageEvent.Source.SKILL, null));
    }

    @Test void blockAndParryReportTheirActualStops() {
        var guard = enemy.getActionController();
        assertTrue(guard.raiseGuard(false));
        assertEquals(ContactResult.BLOCK, resolve(20));
        assertFalse(guard.inHitstop());
        guard.parried();
        assertEquals(new ContactResult(ContactResult.Outcome.PARRY, 0, ActionController.PARRY_STOP), resolve(20));
        assertTrue(guard.inHitstop());
        assertFalse(actions.inHitstop());
    }

    @Test void absorbedDamageIsDistinctFromEmptyDamage() {
        bus.subscribe(Trigger.ON_DAMAGE_TAKEN_PRE, enemy, e -> ((DamageEvent) e.payload).amount = 0);
        assertEquals(ContactResult.NONE, resolve(0));
        assertEquals(ContactResult.ABSORBED, resolve(20));
    }

    @Test void lethalHitDoesNotAskEitherControllerToStop() {
        var action = actions.begin(new FrameData(8, 12, 6));
        assertTrue(resolve(10000).landed());
        assertFalse(enemy.isAlive());
        var result = battle.combat().registerHit(player, enemy, new HitData(32, 15, true), action, false);
        assertEquals(ContactResult.HIT, result);
        assertFalse(actions.inHitstop());
    }

    @Test void onlyOwningActionReceivesCasterStop() {
        var action = actions.begin(new FrameData(8, 12, 6));
        var hit = new HitData(0, 15, true);
        var combat = battle.combat();
        assertEquals(new ContactResult(ContactResult.Outcome.HIT, 0, 15),
            combat.registerHit(player, enemy, hit, Action.FREE, true));
        assertFalse(actions.inHitstop());
        assertEquals(new ContactResult(ContactResult.Outcome.HIT, 15, 15),
            combat.registerHit(player, enemy, hit, action, false));
        assertTrue(actions.inHitstop());
    }
}
