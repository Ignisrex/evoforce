package com.silverignis.ui.staging;

import com.silverignis.input.GameAction;
import org.junit.jupiter.api.Test;

import static com.silverignis.input.GameAction.*;
import static com.silverignis.ui.staging.StagingNavigator.Command.*;
import static org.junit.jupiter.api.Assertions.*;

class StagingNavigatorTest {
    private final int[] sizes = {4, 3, 0};
    private final StagingNavigator nav = new StagingNavigator(key -> sizes[key.ordinal()]);

    private StagingNavigator.Command press(GameAction action) {
        return nav.press(action, 3, 2);
    }

    @Test
    void horizontalMovementPreservesDepthAndClampsAtShorterOrEmptyStacks() {
        press(MOVE_UP);
        press(MOVE_RIGHT);
        press(MOVE_DOWN);
        press(MOVE_RIGHT);
        assertEquals(1, nav.depth());
        press(MOVE_LEFT);
        press(MOVE_DOWN);
        press(MOVE_DOWN);
        assertEquals(3, nav.depth());
        press(MOVE_RIGHT);
        assertEquals(2, nav.depth());
        press(MOVE_RIGHT);
        assertEquals(0, nav.depth());
        press(MOVE_DOWN);
        assertEquals(StagingNavigator.Zone.HAND, nav.zone());
    }

    @Test
    void undoTargetsTailAndRechecksDepthBeforeNextPress() {
        press(MOVE_UP);
        press(MOVE_RIGHT);
        press(MOVE_DOWN);
        assertEquals(UNDO_SLOT, press(SKILL_SELECT_UNDO));
        sizes[0]--;
        assertEquals(1, nav.depth());
        press(MOVE_DOWN);
        sizes[0]--;
        assertEquals(1, nav.depth());
        press(MOVE_UP);
        assertEquals(0, nav.depth());
        press(SKILL_SELECT_CANCEL);
        assertEquals(StagingNavigator.Zone.HAND, nav.zone());
        assertEquals(StagingNavigator.Modal.NONE, nav.modal());
    }

    @Test
    void effectInspectionPreservesStackAndCapturesDraftCommands() {
        press(MOVE_UP);
        press(MOVE_RIGHT);
        press(MOVE_RIGHT);
        press(MOVE_UP);
        assertEquals(StagingNavigator.Zone.EFFECTS, nav.zone());
        press(SKILL_SELECT_CONFIRM);
        assertEquals(StagingNavigator.Modal.EFFECTS, nav.modal());
        press(MOVE_DOWN);
        assertEquals(1, nav.inspectionIndex());
        assertEquals(NONE, press(SKILL_B));
        press(SKILL_SELECT_TUCK);
        press(MOVE_UP);
        assertEquals(1, nav.inspectionIndex());
        press(SKILL_SELECT_TUCK);
        press(SKILL_SELECT_CANCEL);
        press(MOVE_DOWN);
        assertEquals(StagingNavigator.Zone.STACKS, nav.zone());
        assertEquals(1, nav.slotIndex());
        assertEquals(0, nav.depth());
    }

    @Test
    void effectsSwitchSubjectsWithoutUndoingOrCarryingAnInvalidIndex() {
        var picker = new StagingNavigator(key -> 0, 3);
        for (GameAction action : new GameAction[]{MOVE_UP, MOVE_UP, MOVE_RIGHT, SKILL_SELECT_CONFIRM, MOVE_DOWN})
            picker.press(action, 1, 3);
        assertEquals(1, picker.inspectionIndex());
        picker.press(MOVE_LEFT, 1, 3);
        assertEquals(1, picker.inspectionIndex());
        picker.press(MOVE_RIGHT, 1, 3);
        assertEquals(1, picker.subjectIndex());
        picker.press(MOVE_DOWN, 1, 0);
        assertEquals(0, picker.inspectionIndex());
        picker.press(MOVE_RIGHT, 1, 0);
        picker.press(MOVE_RIGHT, 1, 2);
        assertEquals(2, picker.subjectIndex());
        assertEquals(NONE, picker.press(SKILL_SELECT_UNDO, 1, 2));
        assertEquals(StagingNavigator.Modal.NONE, picker.modal());
        picker.press(SKILL_SELECT_CONFIRM, 1, 2);
        assertEquals(0, picker.subjectIndex());
    }

    @Test
    void emptyInspectorClosesWithoutCommitting() {
        press(MOVE_UP);
        press(MOVE_UP);
        press(MOVE_RIGHT);
        press(SKILL_SELECT_CONFIRM);
        assertEquals(NONE, nav.press(MOVE_DOWN, 0, 0));
        assertEquals(0, nav.inspectionIndex());
        assertEquals(NONE, press(SKILL_SELECT_CONFIRM));
        press(MOVE_LEFT);
        assertEquals(StagingNavigator.Zone.OPERATOR, nav.zone());
    }

    @Test
    void onlyHandAndItsDetailCanAssign() {
        press(MOVE_RIGHT);
        assertEquals(ASSIGN_X, press(SKILL_X));
        press(MOVE_UP);
        assertEquals(ASSIGN_Y, press(SKILL_Y));
        assertEquals(1, nav.handIndex());
        assertEquals(UNDO_LAST, press(SKILL_SELECT_UNDO));
        press(MOVE_RIGHT);
        assertEquals(NONE, press(SKILL_B));
        assertEquals(UNDO_SLOT, press(SKILL_SELECT_UNDO));
        press(MOVE_LEFT);
        press(MOVE_UP);
        assertEquals(NONE, press(SKILL_X));
        assertEquals(NONE, press(SKILL_SELECT_UNDO));
    }

    @Test
    void leavingRequiresExplicitRightAndConfirm() {
        press(SKILL_SELECT_CANCEL);
        assertFalse(nav.rightChoice());
        assertEquals(NONE, press(SKILL_SELECT_CONFIRM));
        assertEquals(StagingNavigator.Modal.NONE, nav.modal());
        press(SKILL_SELECT_CANCEL);
        assertEquals(NONE, press(SKILL_X));
        press(MOVE_RIGHT);
        assertEquals(CANCEL, press(SKILL_SELECT_CONFIRM));
    }

    @Test
    void dialogsAndFieldViewCaptureInput() {
        press(SKILL_SELECT_CONFIRM);
        assertEquals(NONE, press(SKILL_SELECT_UNDO));
        press(SKILL_SELECT_TUCK);
        assertTrue(nav.tucked());
        assertEquals(NONE, press(SKILL_SELECT_CONFIRM));
        assertEquals(NONE, press(SKILL_SELECT_CANCEL));
        press(SKILL_SELECT_TUCK);
        assertEquals(StagingNavigator.Modal.COMMIT, nav.modal());
        press(SKILL_SELECT_CANCEL);
        assertEquals(StagingNavigator.Modal.NONE, nav.modal());
        press(SKILL_SELECT_CONFIRM);
        assertEquals(COMMIT, press(SKILL_SELECT_CONFIRM));
    }

    @Test
    void traitTrayCancelAndEmptyHandStayNavigable() {
        press(MOVE_RIGHT);
        press(MOVE_RIGHT);
        nav.clampHand(2);
        assertEquals(1, nav.handIndex());
        nav.clampHand(0);
        assertEquals(0, nav.handIndex());
        press(MOVE_UP);
        press(MOVE_UP);
        press(SKILL_SELECT_CONFIRM);
        assertEquals(StagingNavigator.Modal.TRAITS, nav.modal());
        press(MOVE_RIGHT);
        assertEquals(1, nav.inspectionIndex());
        assertEquals(NONE, press(SKILL_SELECT_CANCEL));
        assertEquals(StagingNavigator.Modal.NONE, nav.modal());
        press(MOVE_DOWN);
        press(MOVE_DOWN);
        assertEquals(UNDO_LAST, press(SKILL_SELECT_UNDO));
    }
}
