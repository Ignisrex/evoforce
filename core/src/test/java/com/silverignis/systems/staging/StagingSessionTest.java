package com.silverignis.systems.staging;

import com.silverignis.components.Caster;
import com.silverignis.components.ManaPool;
import com.silverignis.components.ManaStats;
import com.silverignis.components.Stats;
import com.silverignis.components.Team;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import com.silverignis.skills.Skill;
import com.silverignis.skills.elements.Element;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.FixedStepClock;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.entities.Enemy;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.status.ChillStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.silverignis.skills.slots.SlotKey.*;
import static com.silverignis.systems.staging.StagingRules.Failure.*;
import static org.junit.jupiter.api.Assertions.*;

class StagingSessionTest {
    private final Caster caster = new Caster(Team.PLAYER);
    private final Player player = new Player(1, 1, Monster.BEASTKIN, null, caster, new Stats(1, 1, 100, 1, 1));
    private final ManaPool mana = new ManaPool(new ManaStats(10, 1f));

    StagingSessionTest() {
        player.getStatusContainer().bind(new StatusContext(player, null, new TriggerBus(), null, null, null));
    }

    // Skip only the builder's GL texture and visual registry checks for headless fixtures.
    private Skill card(String id, Element element, int cost, int debt) {
        return card(id, element, cost, debt, 2);
    }

    private Skill card(String id, Element element, int cost, int debt, int cooldown) {
        try {
            var constructor = Skill.class.getDeclaredConstructor(Skill.Builder.class);
            constructor.setAccessible(true);
            Skill skill = constructor.newInstance(Skill.builder().id(id).displayName(id).description(id)
                .element(element).shape(Skill.Shape.BEAM).manaCost(cost).debt(debt).cooldownTurns(cooldown));
            caster.getDeck().add(skill);
            return skill;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private StagingSession open() { return StagingSession.open(player, mana); }

    @Test
    void reservedSkillsSurviveBothExitsWithoutUsingCapacityOrStartingCooldown() {
        var loaded = card("reserved", Element.FIRE, 0, 0);
        caster.loadSkill(loaded, X);
        caster.getSlots().setSlotCapacity(6);
        for (int i = 0; i < 6; i++) card("free" + i, Element.NONE, 0, 0);
        var first = open();
        assertFalse(first.hand().contains(loaded));
        assertEquals(6, first.hand().size());
        assertEquals(0, first.used());
        assertTrue(first.cancel());
        var second = open();
        assertFalse(second.hand().contains(loaded));
        for (int i = 0; i < 6; i++) assertEquals(NONE, second.assign(0, Y));
        assertTrue(second.commit());
        assertEquals(6, caster.getSlots().getSlotsUsed());
        assertEquals(List.of(new Caster.LoadedSkill(loaded, X)), caster.loadedView());
        assertFalse(caster.isOnCooldown(loaded));
        caster.releaseLoadedSkills();
        caster.startCooldown(loaded);
        assertTrue(caster.isOnCooldown(loaded));
        assertTrue(open().hand().isEmpty());
        caster.onTurnStart(3);
        assertEquals(List.of(loaded), open().hand());
    }

    @Test
    void onlySuccessfulDraftEditsInvalidateThePresentation() {
        card("free", Element.FIRE, 0, 0);
        var session = open();
        int start = session.revision();
        assertFalse(session.undoLast());
        assertEquals(INVALID_SELECTION, session.assign(-1, X));
        assertEquals(start, session.revision());
        assertEquals(NONE, session.assign(0, X));
        assertEquals(start + 1, session.revision());
        assertTrue(session.undoLast());
        assertEquals(start + 2, session.revision());
        assertEquals(0, session.pendingCost());
    }

    @Test
    void isolatedDraftCommitsFifoIntoExistingSlotAndClosesOnce() {
        Skill first = card("first", Element.FIRE, 3, 0);
        Skill next = card("next", Element.ICE, 7, 0);
        Skill cooling = card("cooling", Element.NONE, 1, 0);
        caster.startCooldown(cooling);
        var original = caster.getSlots().get(X);
        var session = open();
        assertEquals(2, session.hand().size());
        assertEquals(INVALID_SELECTION, session.assign(-1, X));
        assertEquals(NONE, session.assign(session.hand().indexOf(first), X));
        assertEquals(NONE, session.assign(0, X));
        assertEquals(EMPTY_HAND, session.assign(0, Y));
        assertTrue(original.isEmpty());
        assertEquals(List.of(first, next), session.stack(X));
        assertEquals(10f, mana.getCurrent());
        assertTrue(session.commit());
        assertSame(original, caster.getSlots().get(X));
        assertEquals(List.of(first, next), original.view());
        assertEquals(0f, mana.getCurrent());
        assertEquals(0f, mana.getDebt());
        assertFalse(session.commit());
        assertFalse(session.cancel());
        assertFalse(session.undoLast());
        assertEquals(CLOSED, session.assign(0, B));
        assertTrue(caster.isOnCooldown(cooling));
    }

    @Test
    void prepaidAndFullyDiscountedCardsCanFollowDebtButPaidCardsNeedTotalAllowance() {
        Skill old = card("old", Element.ICE, 3, 0);
        caster.getSlots().get(X).add(old);
        Skill borrow = card("borrow", Element.FIRE, 7, 2);
        Skill free = card("free", Element.ICE, 2, 0);
        Skill paid = card("paid", Element.FIRE, 1, 2);
        player.getStatusContainer().apply(new ChillStatus(2));
        mana.drainAll();
        mana.update(5.25f);
        var session = open();
        assertTrue(session.undoSlot(X));
        assertSame(old, session.hand().getLast());
        assertEquals(NONE, session.assign(session.hand().indexOf(borrow), B));
        assertEquals(1.75f, session.projectedDebt());
        assertEquals(0f, session.available());
        var price = session.preview(session.hand().indexOf(old));
        assertTrue(price.prepaid());
        assertEquals(0, price.cost());
        assertEquals(0, price.chillUsed());
        assertEquals(NONE, session.assign(session.hand().indexOf(old), Y));
        assertEquals(NONE, session.assign(session.hand().indexOf(free), Y));
        assertEquals(DEBT_LIMIT_EXCEEDED, session.assign(0, X));
        assertEquals(List.of(paid), session.hand());
        assertEquals(2, Keywords.chillStacks(player));
        assertEquals(5.25f, mana.getCurrent());
        assertEquals(0f, mana.getDebt());
        assertTrue(session.commit());
        assertEquals(0, Keywords.chillStacks(player));
        assertEquals(1.75f, mana.getDebt());
        assertEquals(session.projectedDebt(), mana.getDebt());
        assertEquals(List.of(old, free), caster.getSlots().get(Y).view());
        assertTrue(caster.getSlots().get(X).isEmpty());
    }

    @Test
    void focusedUndoRefundsTheExactPickWithoutRedistributingChill() {
        Skill a = card("a", Element.ICE, 4, 0);
        Skill b = card("b", Element.ICE, 4, 0);
        player.getStatusContainer().apply(new ChillStatus(3));
        var session = open();
        assertEquals(NONE, session.assign(session.hand().indexOf(a), X));
        assertEquals(1, session.pendingCost());
        assertEquals(4, session.preview(0).cost());
        assertEquals(NONE, session.assign(0, Y));
        assertTrue(session.undoSlot(X));
        assertEquals(4, session.pendingCost());
        assertEquals(0, session.reservedChill());
        assertEquals(1, session.preview(0).cost());
        assertTrue(session.undoLast());
        assertEquals(List.of(a, b), session.hand());
        assertEquals(0, session.pendingCost());
        assertFalse(session.undoLast());
    }

    private Encounter startCombat() {
        var enemy = new Enemy(5, 1, Monster.LICH, null, new Stats(1, 1, 100, 1, 1));
        var encounter = Encounter.create(player, List.of(enemy), new ManaStats(10, 1f), null);
        assertTrue(encounter.tryBeginPlanning());
        assertTrue(encounter.staging().commit());
        encounter.beginCombat();
        encounter.mana().recover(10);
        return encounter;
    }

    @Test
    void oneTurnSkipsNextHandAndPassStillAdvancesOnReentry() {
        Skill skill = card("once", Element.NONE, 1, 0, 1);
        var encounter = startCombat();
        caster.startCooldown(skill);
        caster.update(120f);
        assertTrue(caster.isOnCooldown(skill));
        assertTrue(encounter.tryBeginPlanning());
        assertEquals(2, encounter.turns().number());
        assertTrue(encounter.staging().hand().isEmpty());
        assertTrue(encounter.staging().cancel());
        assertTrue(caster.isOnCooldown(skill));
        encounter.beginCombat();
        encounter.mana().recover(5);
        encounter.listen(Trigger.ON_TURN_START, player, event -> assertFalse(caster.isOnCooldown(skill)));
        assertTrue(encounter.tryBeginPlanning());
        assertEquals(3, encounter.turns().number());
        assertEquals(List.of(skill), encounter.staging().hand());
    }

    @Test
    void threeTurnsSkipThreeHandsAndFreshBattleClearsDeadlines() {
        Skill skill = card("long", Element.NONE, 1, 0, 3);
        var encounter = startCombat();
        caster.startCooldown(skill);
        for (int turn = 2; turn <= 4; turn++) {
            assertTrue(encounter.tryBeginPlanning());
            assertTrue(encounter.staging().hand().isEmpty());
            assertTrue(encounter.staging().commit());
            encounter.beginCombat();
            encounter.mana().recover(5);
        }
        assertTrue(encounter.tryBeginPlanning());
        assertEquals(List.of(skill), encounter.staging().hand());
        encounter.staging().commit();
        encounter.beginCombat();
        caster.startCooldown(skill);
        assertTrue(caster.isOnCooldown(skill));
        startCombat();
        assertFalse(caster.isOnCooldown(skill));
    }

    @Test
    void enemyCooldownStartsAtCastAndIgnoresPlayerTurns() {
        Skill skill = card("one", Element.NONE, 1, 0, 1);
        var encounter = startCombat();
        Enemy enemy = encounter.enemies().getFirst();
        var enemyCaster = enemy.getCaster();
        for (int i = 0; i < 359; i++) enemy.update(FixedStepClock.DT);
        enemyCaster.startCooldown(skill);
        assertTrue(encounter.tryBeginPlanning());
        encounter.tick(6f);
        assertTrue(encounter.staging().cancel());
        encounter.beginCombat();
        for (int i = 0; i < 359; i++) enemy.update(FixedStepClock.DT);
        assertTrue(enemyCaster.isOnCooldown(skill));
        enemy.update(FixedStepClock.DT);
        assertFalse(enemyCaster.isOnCooldown(skill));
    }

    @Test
    void recoveryModifierSlowsEnemyDeckButNotBasicAttack() {
        var enemy = new Caster(Team.ENEMY);
        Skill skill = card("one", Element.NONE, 1, 0, 1);
        Skill basic = card("basic", Element.NONE, 0, 0, 0);
        enemy.setBasicAttack(basic);
        enemy.startCooldown(basic);
        enemy.startCooldown(skill);
        for (int i = 1; i <= 480; i++) {
            enemy.update(FixedStepClock.DT, .75f);
            assertEquals(i < 45, enemy.isOnCooldown(basic));
            assertEquals(i < 480, enemy.isOnCooldown(skill));
        }
    }

    @Test
    void zeroCooldownIsImmediateAndNegativeTurnsAreInvalid() {
        assertThrows(IllegalArgumentException.class, () -> Skill.builder().cooldownTurns(-1));
        Skill skill = card("free", Element.NONE, 1, 0, 0);
        for (Team team : Team.values()) {
            var owner = new Caster(team);
            owner.startCooldown(skill);
            assertFalse(owner.isOnCooldown(skill));
        }
    }

    @Test
    void pendingBurstBlocksNextTurnButLoadingAloneDoesNot() {
        var encounter = startCombat();
        encounter.loadSkill(player, card("burst", Element.FIRE, 1, 0), X);
        assertTrue(encounter.tryBeginPlanning());
        assertTrue(encounter.staging().cancel());
        encounter.beginCombat();
        encounter.mana().recover(10);
        encounter.releaseLoadedSkills(player);
        assertFalse(encounter.tryBeginPlanning());
        assertEquals(2, encounter.turns().number());
    }

    @Test
    void cancellationKeepsOriginalLoadoutAndChillWithoutRestoringBargains() {
        Skill kept = card("kept", Element.NONE, 2, 0);
        Skill bargain = card("returned", Element.FIRE, 3, 0);
        Skill cooling = card("cooling", Element.NONE, 1, 0);
        var encounter = startCombat();
        var battleMana = encounter.mana();
        caster.startCooldown(cooling);
        caster.getSlots().get(X).add(kept);
        caster.getSlots().get(B).add(bargain);
        encounter.skillVars().set(player, bargain.getId(), "bargainSpent", 1);
        Skill ice = card("ice", Element.ICE, 4, 0);
        player.getStatusContainer().apply(new ChillStatus(2));
        assertTrue(encounter.tryBeginPlanning());
        var session = encounter.staging();
        assertTrue(session.stack(B).isEmpty());
        assertTrue(session.undoSlot(X));
        assertEquals(NONE, session.assign(session.hand().indexOf(ice), B));
        assertEquals(2, session.reservedChill());
        assertTrue(session.cancel());
        assertFalse(session.cancel());
        assertFalse(session.commit());
        assertEquals(List.of(kept), caster.getSlots().get(X).view());
        assertTrue(caster.getSlots().get(B).isEmpty());
        assertEquals(2, Keywords.chillStacks(player));
        assertEquals(0f, battleMana.getCurrent());
        assertEquals(0f, battleMana.getDebt());
        assertTrue(caster.isOnCooldown(cooling));
    }

    @Test
    void exactDebtAndSharedCapacityBoundaries() {
        caster.getSlots().setSlotCapacity(1);
        Skill borrow = card("borrow", Element.NONE, 12, 2);
        Skill expensive = card("expensive", Element.NONE, 11, 0);
        var session = open();
        assertEquals(INSUFFICIENT_MANA, session.assign(session.hand().indexOf(expensive), Y));
        assertEquals(0, session.used());
        assertEquals(NONE, session.assign(session.hand().indexOf(borrow), X));
        assertEquals(CAPACITY_REACHED, session.assign(0, B));
        assertEquals(2f, session.projectedDebt());
        assertEquals(1, session.used());
        assertTrue(session.cancel());
        assertEquals(0f, mana.getDebt());
    }
}
