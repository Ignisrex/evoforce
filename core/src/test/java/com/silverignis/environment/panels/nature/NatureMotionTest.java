package com.silverignis.environment.panels.nature;

import com.silverignis.entities.Battlefield;
import com.silverignis.util.PanelGenerator;
import org.junit.jupiter.api.Test;

import static com.silverignis.entities.Battlefield.PanelType.*;
import static org.junit.jupiter.api.Assertions.*;

class NatureMotionTest {
    private final NatureMotion motion = new NatureMotion();
    private final NatureLayout layout = new NatureLayout(42);
    private final Battlefield board = new Battlefield(PanelGenerator.generateMixedPanels());
    private final int index = NatureMotion.index(3, 0);

    @Test
    void initialBoardIsMatureAndNewGrowthDoesNotRebuildEachFrame() {
        assertFalse(motion.update(board, 0));
        assertEquals(1f, motion.heights()[index]);
        board.setPanel(3, 0, FIRE);
        motion.update(board, .01f);
        assertEquals(0f, motion.heights()[index]);
        assertEquals(7, layout.generate(board, motion).size());
        board.setPanel(3, 0, NATURE);
        assertFalse(motion.update(board, NatureMotion.GROW_SECONDS / 2));
        assertEquals(.5f, motion.heights()[index]);
        assertFalse(motion.update(board, NatureMotion.GROW_SECONDS));
        assertEquals(1f, motion.heights()[index]);
    }

    @Test
    void wiltingTileLosesItsLinksThenLeavesTheBatchExactlyOnce() {
        motion.update(board, 0);
        board.setPanel(3, 0, NORMAL);
        assertFalse(motion.update(board, NatureMotion.WILT_SECONDS / 2));
        assertEquals(-.5f, motion.heights()[index]);
        var retiring = layout.generate(board, motion);
        assertEquals(8, retiring.size());
        assertTrue(retiring.getFirst().connections().isEmpty());
        assertTrue(motion.update(board, NatureMotion.WILT_SECONDS / 2));
        assertEquals(7, layout.generate(board, motion).size());
        assertFalse(motion.update(board, .01f));
    }

    @Test
    void interruptedWiltReversesOrClearsForNewTerrain() {
        motion.update(board, 0);
        board.setPanel(3, 0, NORMAL);
        motion.update(board, NatureMotion.WILT_SECONDS / 2);
        board.setPanel(3, 0, NATURE);
        motion.update(board, 0);
        assertEquals(.5f, motion.heights()[index]);
        board.setPanel(3, 0, NORMAL);
        motion.update(board, .01f);
        board.setPanel(3, 0, ICE);
        assertTrue(motion.update(board, .01f));
        assertEquals(7, layout.generate(board, motion).size());
    }
}
