package com.silverignis.util;

import com.silverignis.entities.Battlefield;
import com.silverignis.entities.Battlefield.PanelType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PanelGeneratorTest {
    @Test
    void onlyOpposingFrontColumnsStartAsNature() {
        PanelType[][] mixed = PanelGenerator.generateMixedPanels();
        PanelType[][] plain = PanelGenerator.generatePanels();
        for (int c = 0; c < Battlefield.COLS; c++) {
            for (int r = 0; r < Battlefield.ROWS; r++) {
                assertEquals(c == 3 || c == 4 ? PanelType.NATURE : PanelType.NORMAL, mixed[c][r]);
                assertEquals(PanelType.NORMAL, plain[c][r]);
            }
        }
    }
}
