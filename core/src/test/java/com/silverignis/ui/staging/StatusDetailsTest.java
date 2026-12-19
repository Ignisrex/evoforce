package com.silverignis.ui.staging;

import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.TriggerBus;
import com.silverignis.systems.combat.status.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StatusDetailsTest {
    @Test
    void reservationsChangeTheReadoutWithoutConsumingChill() {
        var chill = new ChillStatus(3);
        var entry = StatusDetails.from(chill);
        assertEquals("x1", entry.summary(2));
        assertEquals("RESERVED", entry.summary(3));
        assertEquals("3 AVAILABLE   /   0 RESERVED", entry.reading(0));
        assertEquals(3, chill.stacks());
    }

    @Test
    void snapshotPrioritizesChillThenHarmfulEffectsAndExcludesExpiredEntries() {
        var statuses = new StatusContainer(null);
        statuses.bind(new StatusContext(null, null, new TriggerBus(), null, null, null));
        statuses.apply(new MagicUpStatus(8));
        statuses.apply(new BurnStatus(3.25f));
        statuses.apply(new ChillStatus(1));
        statuses.apply(new StunStatus(0));
        var snapshot = StatusDetails.capture(statuses);
        statuses.remove(StatusType.BURN);
        assertEquals(List.of(StatusType.CHILL, StatusType.BURN, StatusType.MAGIC_UP),
            snapshot.stream().map(StatusDetails::type).toList());
        assertEquals("3.3s", snapshot.get(1).summary(0));
    }

    @Test
    void frozenAndBuildingFreezeHaveDistinctReadings() {
        assertEquals("FROZEN", StatusDetails.from(new FreezeStatus(3)).name());
        assertEquals("x2   /   4.0s LEFT", StatusDetails.from(new FreezeStatus(2)).reading(0));
        assertTrue(StatusDetails.from(new RegenStatus(4, 7)).description().contains("7 HP"));
    }
}
