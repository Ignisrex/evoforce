package com.silverignis.systems.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DamageShareTest {

    @Test
    void lastPartTakesTheRemainder() {
        int[] expected = {4, 4, 4, 4, 4, 5};
        for (int i = 0; i < 6; i++) assertEquals(expected[i], DamageSystem.share(25, i, 6));
    }

    @Test
    void partsAlwaysSumToTheTotal() {
        for (int total = 0; total <= 60; total++) {
            for (int parts = 1; parts <= 9; parts++) {
                int sum = 0;
                for (int i = 0; i < parts; i++) sum += DamageSystem.share(total, i, parts);
                assertEquals(total, sum, total + " over " + parts);
            }
        }
    }

    @Test
    void onePartIsTheWholeHit() {
        assertEquals(25, DamageSystem.share(25, 0, 1));
    }
}
