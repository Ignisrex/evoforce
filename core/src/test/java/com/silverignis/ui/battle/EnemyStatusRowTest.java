package com.silverignis.ui.battle;

import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.status.*;
import org.junit.jupiter.api.Test;

import static com.silverignis.systems.combat.StatusType.*;
import static org.junit.jupiter.api.Assertions.*;

class EnemyStatusRowTest {
    private final StatusContainer statuses = new StatusContainer(null);
    EnemyStatusRowTest() {
        statuses.bind(new StatusContext(null, null, new TriggerBus(), null, null, null));
    }
    private final EnemyStatusRow row = new EnemyStatusRow();

    @Test void characterOnlyAndResourceEffectsDoNotUseSlots() {
        statuses.apply(new ShieldStatus(2));
        statuses.apply(new StunStatus(2));
        statuses.apply(new FreezeStatus(3));
        statuses.apply(new MetabolizeStatus(1, null));
        statuses.apply(new ChillStatus(1));
        row.refresh(statuses);
        assertEquals(0, row.count);
        assertEquals(0, row.overflow);
    }

    @Test void priorityIgnoresApplicationOrderAndPromotesOverflow() {
        statuses.apply(new BurnStatus(2));
        statuses.apply(new PoisonStatus(1));
        statuses.apply(new FreezeStatus(1));
        statuses.apply(new CombustionStatus(1));
        statuses.apply(new StunStatus(2));
        statuses.apply(new ShieldStatus(2));
        row.refresh(statuses);
        assertArrayEquals(new Object[]{FREEZE, COMBUSTION, POISON}, row.visible);
        assertEquals(1, row.overflow);
        statuses.apply(new FreezeStatus(2));
        row.refresh(statuses);
        assertArrayEquals(new Object[]{COMBUSTION, POISON, BURN}, row.visible);
        assertEquals(0, row.overflow);
    }
}
