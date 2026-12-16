package com.silverignis.ui.staging;

import com.silverignis.input.InputManager;
import com.silverignis.input.InputPrompts;
import com.silverignis.ui.staging.StagingControls.Hint;
import com.silverignis.ui.staging.StagingNavigator.Modal;
import com.silverignis.ui.staging.StagingNavigator.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.silverignis.input.GameAction.MOVE_RIGHT;
import static com.silverignis.input.InputDevice.GAMEPAD;
import static org.junit.jupiter.api.Assertions.*;

class StagingControlsTest {
    private final InputManager input = new InputManager();
    private final InputPrompts prompts = new InputPrompts(input);

    @Test
    void promptKeysFollowDeviceAndNeverUseBForBack() {
        var keys = StagingControls.hints(prompts, Zone.HAND, Modal.NONE, false, 6, true, new StagingControls.StackFocus(null, true, true));
        assertTrue(keys.contains(new Hint("1 2 3", "Assign")));
        assertTrue(keys.contains(new Hint("BACKSPACE", "Undo")));
        assertTrue(keys.contains(new Hint("ESC", "Leave")));
        input.set(GAMEPAD, MOVE_RIGHT, true);
        var pad = StagingControls.hints(prompts, Zone.HAND, Modal.NONE, false, 6, true, new StagingControls.StackFocus(null, true, true));
        assertTrue(pad.contains(new Hint("X Y B", "Assign")));
        assertTrue(pad.contains(new Hint("VIEW", "Leave")));
        assertTrue(pad.contains(new Hint("LB", "Undo")));
    }

    @Test
    void emptyHandsAndStacksDoNotAdvertiseMissingActions() {
        for (Zone zone : List.of(Zone.HAND, Zone.DETAIL, Zone.STACKS)) {
            var hints = StagingControls.hints(prompts, zone, Modal.NONE, false, 0, false, new StagingControls.StackFocus(null, true, true));
            assertFalse(hints.stream().anyMatch(h -> h.action().equals("Assign") || h.action().startsWith("Undo")));
        }
        var stack = StagingControls.hints(prompts, Zone.STACKS, Modal.NONE, false, 6, false, new StagingControls.StackFocus("Ice Beam", false, true));
        assertTrue(stack.contains(new Hint("BACKSPACE", "Undo Ice Beam")));
        assertFalse(stack.stream().anyMatch(h -> h.action().equals("Assign")));
    }

    @Test
    void fieldAndDialogsReplaceUnderlyingShortcuts() {
        for (Modal modal : Modal.values()) {
            var field = StagingControls.hints(prompts, Zone.HAND, modal, true, 6, true, new StagingControls.StackFocus(null, true, true));
            assertEquals(List.of(new Hint("TAB", "Return to staging")), field);
            if (modal == Modal.NONE) continue;
            var dialog = StagingControls.hints(prompts, Zone.HAND, modal, false, 6, true, new StagingControls.StackFocus(null, true, true));
            assertFalse(dialog.stream().anyMatch(h -> h.action().equals("Assign") || h.action().equals("Undo")));
        }
    }
}
