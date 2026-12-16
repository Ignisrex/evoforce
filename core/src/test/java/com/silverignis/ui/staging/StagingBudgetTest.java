package com.silverignis.ui.staging;

import com.silverignis.systems.staging.StagingRules.Preview;
import org.junit.jupiter.api.Test;

import static com.silverignis.systems.staging.StagingRules.Failure.*;
import static org.junit.jupiter.api.Assertions.*;

class StagingBudgetTest {
    @Test
    void eligiblePickPreservesFractionalManaAndShowsTotalDebt() {
        var first = StagingBudget.project(5.25f, 0, new Preview(2, 0, false, 0, NONE));
        assertEquals(3.25f, first.after());
        var second = StagingBudget.project(first.after(), 0, new Preview(4, 0, false, 0.75f, NONE));
        assertEquals(0f, second.after());
        assertTrue(second.hint().contains("DEBT 0.75"));
    }

    @Test
    void blockedOrHiddenPickDoesNotPreviewSpending() {
        var blocked = StagingBudget.project(2, 0, new Preview(3, 0, false, 1, INSUFFICIENT_MANA));
        assertEquals(2f, blocked.after());
        assertFalse(blocked.hint().isEmpty());
        assertEquals("", StagingBudget.project(2, 0, null).hint());
    }

    @Test
    void prepaidPickPreservesDebtAndRoundingNeverOverstatesBudget() {
        var free = StagingBudget.project(0, 0.75f, new Preview(0, 0, true, 0.75f, NONE));
        assertEquals(0.75f, free.debt());
        assertEquals("NO MANA COST", free.hint());
        assertEquals("0.01", StagingBudget.debtText(0.001f));
        assertEquals("1.99", StagingBudget.manaText(1.999f));
    }
}
