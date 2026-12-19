package com.silverignis.skills;

import com.silverignis.systems.FixedStepClock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProjectileConfigTest {
    @Test void straightShotsRetainDistinctSpeedsAndWidths() {
        assertEquals(10f, SkillTargeting.projectile(null).getSpeed(), .0001f);
        var wide = ProjectileConfig.straight(7f, 2);
        assertEquals(7f, wide.getSpeed(), .0001f);
        assertEquals(2, wide.getRowSpan());
        assertEquals(16f, ProjectileConfig.straight(16f).getSpeed(), .0001f);
    }

    @Test void lobLandsOnTick24WithoutChangingItsZone() {
        var lob = ProjectileConfig.lob(2, 2f, 3f, .5f);
        assertTrue(23 * FixedStepClock.DT < ProjectileConfig.LOB_FLIGHT_TIME);
        assertTrue(24 * FixedStepClock.DT >= ProjectileConfig.LOB_FLIGHT_TIME);
        assertEquals(2, lob.getTargetRange());
        assertEquals(2f, lob.getArcHeight());
        assertEquals(3f, lob.getZoneDuration());
        assertEquals(.5f, lob.getZoneTickInterval());
    }
}
