package com.silverignis.systems.combat.status;

import com.silverignis.entities.Battlefield;
import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.StatusType;

public final class CombustionStatus extends StackStatus {
    public static final int DETONATE_THRESHOLD = 2;
    public static final int EXPLOSION_DMG = 50;

    public CombustionStatus(int stacks) {
        super(StatusType.COMBUSTION, stacks);
    }

    @Override protected void afterApplication(StatusContainer statuses, StatusContext ctx) {
        if (stacks < DETONATE_THRESHOLD) return;
        expire();
        int col = ctx.owner().getCol(), row = ctx.owner().getRow();
        ctx.damageOwner(type, EXPLOSION_DMG);
        ctx.battlefield().setPanel(col, row, Battlefield.PanelType.FIRE);
    }
}
