package com.silverignis.ui.battle;

import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.status.*;
import org.junit.jupiter.api.Test;

import static com.silverignis.systems.combat.StatusType.*;
import static org.junit.jupiter.api.Assertions.*;

class EnemyStatusRowTest {
    private final StatusContainer statuses = new StatusContainer(null);
    private final TriggerBus bus = new TriggerBus();
    private final EnemyStatusRow row = new EnemyStatusRow();

    @Test void characterOnlyAndResourceEffectsDoNotUseSlots() {
        statuses.apply(new ShieldStatus(2), bus);
        statuses.apply(new StunStatus(2), bus);
        statuses.apply(new FreezeStatus(3), bus);
        statuses.apply(new MetabolizeStatus(1, null), bus);
        statuses.apply(new ChillStatus(1), bus);
        row.refresh(statuses);
        assertEquals(0, row.count);
        assertEquals(0, row.overflow);
    }

    @Test void priorityIgnoresApplicationOrderAndPromotesOverflow() {
        statuses.apply(new BurnStatus(2), bus);
        statuses.apply(new PoisonStatus(1), bus);
        statuses.apply(new FreezeStatus(1), bus);
        statuses.apply(new CombustionStatus(1), bus);
        statuses.apply(new StunStatus(2), bus);
        statuses.apply(new ShieldStatus(2), bus);
        row.refresh(statuses);
        assertArrayEquals(new Object[]{FREEZE, COMBUSTION, POISON}, row.visible);
        assertEquals(1, row.overflow);
        statuses.apply(new FreezeStatus(2), bus);
        row.refresh(statuses);
        assertArrayEquals(new Object[]{COMBUSTION, POISON, BURN}, row.visible);
        assertEquals(0, row.overflow);
    }
}
