package com.silverignis.ui.staging;

import org.junit.jupiter.api.Test;
import static com.silverignis.ui.staging.HandLayout.*;
import static org.junit.jupiter.api.Assertions.*;

class HandLayoutTest {
    @Test
    void shortHandsAreCenteredAndOverflowNeverCompressesCards() {
        for (int size = 1; size <= 12; size++) {
            for (int focus = 0; focus < size; focus++) {
                HandLayout layout = HandLayout.follow(size, focus, 0);
                int last = size - 1 - layout.hiddenRight();
                assertEquals(CENTER, (layout.x(layout.first()) + layout.x(last) + WIDTH) / 2f, 0.001f);
                assertTrue(layout.x(focus) > 0 && layout.x(focus) + WIDTH < CENTER * 2);
                for (int i = layout.first(); i < last; i++) {
                    assertEquals(STEP, layout.x(i + 1) - layout.x(i), 0.001f);
                    assertTrue(layout.x(i) + WIDTH < layout.x(i + 1));
                }
            }
        }
    }

    @Test
    void scrollsOnlyAtEdgesAndClampsWhenCardsLeaveTheHand() {
        assertEquals(1, HandLayout.follow(8, 6, 0).first());
        assertEquals(1, HandLayout.follow(8, 1, 1).first());
        assertEquals(0, HandLayout.follow(8, 0, 1).first());
        assertEquals(0, HandLayout.follow(6, 5, 2).first());
        assertEquals(0, HandLayout.follow(0, 0, 1).first());
    }
}
