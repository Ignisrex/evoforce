package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.StatusType;

public class ChillStatus extends StackStatus {
    public ChillStatus(int stacks) {
        super(StatusType.CHILL, stacks);
    }

    public void consume(int count) { consumeStacks(count); }
}
