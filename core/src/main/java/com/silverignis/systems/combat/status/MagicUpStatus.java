package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.StatusType;

public class MagicUpStatus extends TurnStatus {
    public MagicUpStatus(int turns) {
        super(StatusType.MAGIC_UP, turns);
    }
}
