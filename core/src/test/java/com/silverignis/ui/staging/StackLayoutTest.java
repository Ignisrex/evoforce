package com.silverignis.ui.staging;

import org.junit.jupiter.api.Test;

import static com.silverignis.ui.staging.StackLayout.*;
import static org.junit.jupiter.api.Assertions.*;

class StackLayoutTest {
    @Test
    void everyInspectionDepthKeepsRowsInOrderAndClearOfTheHand() {
        for (int count = 1; count <= 12; count++) {
            for (int focus = 0; focus < count; focus++) {
                StackLayout layout = new StackLayout(count, focus);
                float top = TOP;
                for (int i = 0; i < count; i++) {
                    float height = i == focus ? HEIGHT : layout.step();
                    assertEquals(top, layout.y(i) + height, 0.0001f);
                    top = layout.y(i);
                }
                assertTrue(top >= BOTTOM - 0.0001f);
            }
        }
        assertTrue(BOTTOM > HandLayout.Y + HandLayout.HEIGHT + HandLayout.LIFT);
    }
}
