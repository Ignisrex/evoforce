package com.silverignis.skills;

import com.silverignis.skills.SkillTargeting.*;
import org.junit.jupiter.api.Test;

import static com.silverignis.skills.Skill.Shape.*;
import static com.silverignis.skills.SkillTargeting.resolve;
import static org.junit.jupiter.api.Assertions.*;

class SkillTargetingTest {
    @Test
    void strikeSeparatesMovementFromDamage() {
        assertEquals(new StrikeGeometry(3, 4, 1, 2), resolve(STRIKE, null, 2, 2, 1));
        assertEquals(new StrikeGeometry(3, 4, 2, 2), resolve(STRIKE, new StrikeConfig(1, 2), 2, 2, 1));
        assertEquals(new StrikeGeometry(4, 3, 2, 0), resolve(STRIKE, new StrikeConfig(1, 2), 5, 0, -1));
    }

    @Test void strikeStopsBeforeNearestOccupantAndRetainsSweepWidth() {
        var claw = new StrikeConfig(2, 2);
        var adjacent = SkillTargeting.strike(claw, 2, 1, 1, false, c -> c == 3);
        assertEquals(new StrikeGeometry(2, 3, 2, 1), adjacent);
        assertTrue(adjacent.hits(3, 1));
        assertTrue(adjacent.hits(4, 1));
        assertFalse(adjacent.hits(4, 0));
        assertFalse(adjacent.hits(2, 1));
        var west = SkillTargeting.strike(claw, 6, 2, -1, false, c -> c == 4 || c == 3);
        assertEquals(new StrikeGeometry(5, 4, 2, 2), west);
        assertEquals(3, west.hitCol(1));
        assertTrue(west.hits(3, 2));
        assertFalse(west.hits(2, 2));
        assertEquals(new StrikeGeometry(4, 5, 2, 1), SkillTargeting.strike(claw, 2, 1, 1, false, c -> false));
    }

    @Test void dashReservesTheLastTileAndClipsTheSweepAtBothEdges() {
        var claw = new StrikeConfig(2, 2);
        assertEquals(new StrikeGeometry(6, 7, 1, 0), resolve(STRIKE, claw, 5, 0, 1));
        assertEquals(new StrikeGeometry(1, 0, 1, 0), resolve(STRIKE, claw, 1, 0, -1));
        assertEquals(0, SkillTargeting.strike(claw, 7, 0, 1, false, c -> false).hitTiles());
        assertEquals(1, new StrikeConfig(1, 2).maxDash(true));
        assertEquals(0, new StrikeConfig(0, 1).maxDash(false));
    }

    @Test
    void beamsAndTravelLanesRemainDistinct() {
        assertEquals(new Beam(3, 7, 2), resolve(BEAM, null, 2, 2, 1));
        assertEquals(new Beam(4, 0, 1), resolve(BEAM, null, 5, 1, -1));
        assertEquals(new Lane(3, 7, 2, 1), resolve(PROJECTILE, null, 2, 2, 1));
        var wide = ProjectileConfig.straight(5, 2);
        for (int row = 0; row < 4; row++)
            assertEquals(new Lane(4, 0, Math.min(2, row), 2), resolve(PROJECTILE, wide, 5, row, -1));
    }

    @Test
    void lobsOnlyTargetTheClampedLandingTile() {
        var lob = ProjectileConfig.lob(2, 2, 3, 1);
        assertEquals(new Landing(4, 2), resolve(PROJECTILE, lob, 2, 2, 1));
        assertEquals(new Landing(0, 0), resolve(PROJECTILE, lob, 1, 0, -1));
        assertEquals(new Landing(7, 3), resolve(PROJECTILE, lob, 6, 3, 1));
    }

    @Test
    void zonePlacementPullAndSelfAreDistinct() {
        assertEquals(new Zone(3, 2, false), resolve(ZONE, null, 2, 2, 1));
        assertEquals(new Zone(4, 3, true), resolve(ZONE, new ZoneConfig(true, 6, 1), 5, 3, -1));
        assertEquals(new Self(2, 2), resolve(AURA, null, 2, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> resolve(BEAM, null, 2, 2, 0));
    }
}
