package com.silverignis.input;

import com.badlogic.gdx.Input.Keys;
import com.silverignis.skills.slots.SlotKey;
import org.junit.jupiter.api.Test;

import static com.silverignis.input.GameAction.*;
import static com.silverignis.input.InputDevice.*;
import static org.junit.jupiter.api.Assertions.*;

class InputPromptsTest {
    private final InputManager input = new InputManager();
    private final InputPrompts prompts = new InputPrompts(input);

    @Test
    void labelsFollowActualKeyboardAndGamepadBindings() {
        assertEquals("Q", prompts.label(MENU_OPEN));
        assertEquals("TAB", prompts.label(SKILL_SELECT_TUCK));
        assertEquals("BACKSPACE", prompts.label(SKILL_SELECT_UNDO));
        assertEquals("J", prompts.label(ATTACK_BASIC));
        assertEquals("E", prompts.label(LOAD_MODIFIER));
        assertEquals("R", prompts.label(EXECUTE_BURST));
        assertEquals("1", prompts.slot(SlotKey.X));
        assertEquals("2", prompts.slot(SlotKey.Y));
        assertEquals("3", prompts.slot(SlotKey.B));
        input.set(GAMEPAD, GUARD, true);
        assertEquals("LT", prompts.label(MENU_OPEN));
        assertEquals("LB", prompts.label(GUARD));
        assertEquals("RB", prompts.label(SKILL_SELECT_TUCK));
        assertEquals("LB", prompts.label(SKILL_SELECT_UNDO));
        assertEquals("A", prompts.label(ATTACK_BASIC));
        assertEquals("RB", prompts.label(LOAD_MODIFIER));
        assertEquals("RT", prompts.label(EXECUTE_BURST));
        assertEquals("X", prompts.slot(SlotKey.X));
        assertEquals("Y", prompts.slot(SlotKey.Y));
        assertEquals("B", prompts.slot(SlotKey.B));
    }

    @Test
    void keyboardStagingLoadingAndExecutionAreIndependent() {
        KeyboardInputSource keyboard = new KeyboardInputSource(input);
        keyboard.keyDown(Keys.E);
        keyboard.keyDown(Keys.NUM_1);
        keyboard.keyUp(Keys.E);
        var frame = input.nextFrame(1);
        assertTrue(frame.pressed(LOAD_MODIFIER));
        assertTrue(frame.pressed(SKILL_X));
        assertFalse(frame.pressed(EXECUTE_BURST));
        assertFalse(frame.pressed(MENU_OPEN));
        keyboard.keyDown(Keys.R);
        assertTrue(input.nextFrame(2).pressed(EXECUTE_BURST));
        keyboard.keyDown(Keys.Q);
        assertTrue(input.nextFrame(3).pressed(MENU_OPEN));
    }

    @Test
    void repeatedPollAndReleaseCannotStealFocusOrDuplicateInput() {
        input.set(GAMEPAD, SKILL_X, true);
        new KeyboardInputSource(input).keyDown(Keys.NUM_1);
        input.set(GAMEPAD, SKILL_X, true);
        assertEquals("1", prompts.slot(SlotKey.X));
        input.set(GAMEPAD, SKILL_X, false);
        assertEquals("1", prompts.slot(SlotKey.X));
        InputFrame frame = input.nextFrame(1);
        assertTrue(frame.isHeld(SKILL_X));
        assertEquals(1, frame.events().size());
        assertTrue(input.nextFrame(2).events().isEmpty());
    }
}
