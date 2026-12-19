package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.StatusType;

/** Buildup persists between turns. Hits during the lockout cannot extend it or bank another freeze. */
public final class FreezeStatus extends StackStatus {
    public static final int FREEZE_THRESHOLD = 3;

    public FreezeStatus(int stacks) {
        super(StatusType.FREEZE, stacks);
    }

    @Override protected void afterApplication(StatusContainer statuses, StatusContext ctx) {
        if (statuses.has(StatusType.FROZEN)) {
            expire();
        } else if (stacks >= FREEZE_THRESHOLD) {
            expire();
            statuses.apply(new FrozenStatus());
        }
    }
}
