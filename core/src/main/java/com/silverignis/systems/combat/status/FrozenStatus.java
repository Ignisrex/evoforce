package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.StatusType;

/** The three-second incapacitation produced by consuming Freeze buildup. */
public final class FrozenStatus extends TimedStatus {
    public static final float SECONDS = 3f;

    public FrozenStatus() {
        super(StatusType.FROZEN, SECONDS, 0f);
    }

    @Override public boolean blocksMovement() { return true; }
    @Override public boolean blocksAttack() { return true; }
    @Override public boolean blocksCasting() { return true; }
}
