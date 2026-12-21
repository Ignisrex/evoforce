package com.silverignis.systems.ai;

import com.silverignis.skills.SkillTargeting.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnemyIntentTest {
    @Test void warningBeginsAfterDeclarationAndEndsBeforeCast() {
        var intent = new EnemyIntent(null, 4, 1, new Landing(2, 1));
        assertEquals(7, intent.castTick());
        List<Float> strengths = new ArrayList<>();
        for (int tick = 0; tick <= 7; tick++) {
            intent.emitWarning(tick, (c, r, t) -> strengths.add(t));
            assertEquals(Math.min(tick, 6), strengths.size());
        }
        assertEquals(0.5f, strengths.getFirst());
        for (int tick = 2; tick <= 4; tick++) assertEquals(1f, strengths.get(tick - 1));
        for (int tick = 5; tick <= 6; tick++) assertEquals((7 - tick) / 3f, strengths.get(tick - 1));
    }

    @Test void lanesExtendThroughBothTeamsToTheFarEdge() {
        assertEquals(List.of(51, 41, 31, 21, 11, 1), tiles(new Beam(5, 0, 1)));
        assertEquals(List.of(22, 23, 12, 13, 2, 3), tiles(new Lane(2, 0, 2, 2)));
    }

    @Test void localizedWarningsExcludeTravelDashAndSelf() {
        assertEquals(List.of(31, 21), tiles(new StrikeGeometry(4, 3, 2, 1)));
        assertEquals(List.of(32), tiles(new Landing(3, 2)));
        assertEquals(List.of(30), tiles(new Zone(3, 0, true)));
        assertEquals(List.of(), tiles(new Self(5, 1)));
    }

    private static List<Integer> tiles(Pattern pattern) {
        List<Integer> cells = new ArrayList<>();
        EnemyIntent.emit(pattern, 3, (col, row, strength) -> cells.add(10 * col + row));
        return cells;
    }
}
