package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.StatusType;

public class PowerUpStatus extends TurnStatus {
    public PowerUpStatus(int turns) {
        super(StatusType.POWER_UP, turns);
    }
}
