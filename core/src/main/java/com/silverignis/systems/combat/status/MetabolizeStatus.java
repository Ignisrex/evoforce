package com.silverignis.systems.combat.status;

import com.silverignis.components.ManaPool;
import com.silverignis.systems.combat.*;

public class MetabolizeStatus extends PeriodicStackStatus {

    public static final int MANA_PER_TICK = 1;

    private final ManaPool mana;

    public MetabolizeStatus(int stacks, ManaPool mana) {
        super(StatusType.METABOLIZE, stacks);
        this.mana = mana;
    }

    @Override
    protected void onTick(StatusContext ctx) {
        if (mana != null) mana.recover(MANA_PER_TICK);
    }
}
