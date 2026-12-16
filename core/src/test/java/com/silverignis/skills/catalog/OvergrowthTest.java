package com.silverignis.skills.catalog;

import static com.silverignis.entities.Battlefield.PanelType.NATURE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.silverignis.entities.Battlefield;
import com.silverignis.util.PanelGenerator;
import org.junit.jupiter.api.Test;

class OvergrowthTest {

    @Test
    void skipsNatureTilesBehindTheCaster() {
        Battlefield board = new Battlefield(PanelGenerator.generatePanels());
        assertEquals(2, Overgrowth.firstBareColumn(board, 3, 1, -1));

        board.setPanel(2, 1, NATURE);
        assertEquals(1, Overgrowth.firstBareColumn(board, 3, 1, -1));
        assertEquals(2, Overgrowth.firstBareColumn(board, 3, 0, -1));

        board.setPanel(1, 1, NATURE);
        board.setPanel(0, 1, NATURE);
        assertEquals(-1, Overgrowth.firstBareColumn(board, 3, 1, -1));
        assertEquals(-1, Overgrowth.firstBareColumn(board, 0, 0, -1));

        assertEquals(5, Overgrowth.firstBareColumn(board, 4, 1, 1));
    }
}
