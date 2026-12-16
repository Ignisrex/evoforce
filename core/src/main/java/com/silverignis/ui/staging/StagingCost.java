package com.silverignis.ui.staging;

import com.silverignis.systems.staging.StagingRules.Failure;
import com.silverignis.systems.staging.StagingRules.Preview;

/** Chill can coexist with any eligibility state. A zero-cost pick never adds debt. */
public enum StagingCost {
    NORMAL, FREE_OR_REDUCED, BORROW, UNAFFORDABLE;

    public static StagingCost of(Preview price) {
        if (price.failure() == Failure.INSUFFICIENT_MANA || price.failure() == Failure.DEBT_LIMIT_EXCEEDED)
            return UNAFFORDABLE;
        if (price.cost() == 0) return FREE_OR_REDUCED;
        if (price.allowed() && price.projectedDebt() > 0) return BORROW;
        return price.chillUsed() > 0 ? FREE_OR_REDUCED : NORMAL;
    }
}
