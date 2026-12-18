package com.silverignis.ui.battle;

import com.silverignis.components.ActionController;
import com.silverignis.components.ManaPool;
import com.silverignis.components.ManaStats;
import org.junit.jupiter.api.Test;

import static com.silverignis.ui.battle.ManaBarHud.State.*;
import static org.junit.jupiter.api.Assertions.*;

class VitalsTest {
    @Test
    void stagingUsesExactGateAndSuppressesPromptsDuringBurstOrFieldView() {
        ManaPool mana = new ManaPool(new ManaStats(10, 1f));
        assertEquals(FULL, ManaBarHud.state(mana, false, false));
        mana.commitStaged(12);
        mana.update(1.75f);
        assertEquals(DEBT, ManaBarHud.state(mana, false, false));
        mana.update(0.25f);
        assertEquals(CHARGING, ManaBarHud.state(mana, false, false));
        mana.update(4.75f);
        assertEquals(CHARGING, ManaBarHud.state(mana, false, false));
        mana.update(0.25f);
        assertEquals(READY, ManaBarHud.state(mana, false, false));
        assertEquals(BURST, ManaBarHud.state(mana, true, false));
        assertEquals(TUCKED, ManaBarHud.state(mana, false, true));
        mana.recover(5);
        assertEquals(FULL, ManaBarHud.state(mana, false, false));
        assertTrue(mana.trySpend(6));
        assertEquals(CHARGING, ManaBarHud.state(mana, false, false));
    }

    @Test
    void damageTrailHoldsThenCatchesUpAndHealingClearsHistory() {
        HealthTrail trail = new HealthTrail();
        trail.reset(1f);
        trail.damage(0.6f);
        trail.advance(HealthTrail.DELAY);
        assertEquals(1f, trail.ratio());
        trail.advance(HealthTrail.DURATION / 2);
        assertEquals(0.8f, trail.ratio(), 0.001f);
        trail.damage(0.4f);
        assertEquals(0.8f, trail.ratio(), 0.001f);
        trail.advance(1f);
        assertEquals(0.4f, trail.ratio(), 0.001f);
        trail.damage(0.2f);
        trail.reset(0.3f);
        assertEquals(0.3f, trail.ratio());
    }

    @Test
    void guardBreakSurvivesMultipleTicksBetweenRenders() {
        ActionController controller = new ActionController();
        assertTrue(controller.raiseGuard());
        controller.dropGuard();
        assertEquals(0, controller.guardBreaks());
        assertTrue(controller.raiseGuard());
        for (int i = 1; i < ActionController.GUARD_HOLD_TICKS; i++) controller.advance();
        assertEquals(0, controller.guardBreaks());
        controller.advance();
        assertEquals(1, controller.guardBreaks());
        controller.advance();
        assertEquals(1, controller.guardBreaks());
    }
}
