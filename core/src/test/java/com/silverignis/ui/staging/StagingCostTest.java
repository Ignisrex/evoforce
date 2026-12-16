package com.silverignis.ui.staging;

import com.silverignis.systems.staging.StagingRules.Preview;
import org.junit.jupiter.api.Test;

import static com.silverignis.systems.staging.StagingRules.Failure.*;
import static com.silverignis.ui.staging.StagingCost.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StagingCostTest {
    @Test
    void distinguishesFreePicksFromNewDebt() {
        assertEquals(NORMAL, of(new Preview(2, 0, false, 0, NONE)));
        assertEquals(FREE_OR_REDUCED, of(new Preview(0, 0, true, 1, NONE)));
        assertEquals(FREE_OR_REDUCED, of(new Preview(0, 0, false, 1, NONE)));
        assertEquals(FREE_OR_REDUCED, of(new Preview(1, 1, false, 0, NONE)));
        assertEquals(BORROW, of(new Preview(2, 1, false, 0.75f, NONE)));
    }

    @Test
    void affordabilityTakesPriorityOverChillAndIgnoresSlotCapacity() {
        assertEquals(UNAFFORDABLE, of(new Preview(1, 1, false, 0, INSUFFICIENT_MANA)));
        assertEquals(UNAFFORDABLE, of(new Preview(4, 0, false, 3, DEBT_LIMIT_EXCEEDED)));
        assertEquals(NORMAL, of(new Preview(2, 0, false, 0, CAPACITY_REACHED)));
    }
}
