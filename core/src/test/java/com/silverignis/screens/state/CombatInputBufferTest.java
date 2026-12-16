package com.silverignis.screens.state;

import com.silverignis.input.GameAction;
import com.silverignis.input.InputManager;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.input.GameAction.*;
import static com.silverignis.input.InputDevice.GAMEPAD;
import static org.junit.jupiter.api.Assertions.*;

class CombatInputBufferTest {
    private final InputManager input = new InputManager();
    private final List<String> accepted = new ArrayList<>();
    private boolean ready;
    private int tick;
    private final CombatInputBuffer buffer = new CombatInputBuffer((action, loading) -> {
        if (ready) accepted.add(action + "/" + loading);
        return ready;
    });

    private void press(GameAction action) { input.set(GAMEPAD, action, true); }
    private void release(GameAction action) { input.set(GAMEPAD, action, false); }
    private void advance() { buffer.accept(input.nextFrame(++tick)); }

    @Test
    void releaseDoesNotExecuteAndHeldTriggerDoesNotRepeat() {
        ready = true;
        press(LOAD_MODIFIER);
        press(SKILL_SELECT_TUCK);
        press(SKILL_X);
        release(LOAD_MODIFIER);
        press(SKILL_Y);
        advance();
        assertEquals(List.of("SKILL_X/true", "SKILL_Y/false"), accepted);
        press(EXECUTE_BURST);
        advance();
        advance();
        release(EXECUTE_BURST);
        advance();
        assertEquals(List.of("SKILL_X/true", "SKILL_Y/false", "EXECUTE_BURST/false"), accepted);
    }

    @Test
    void aBufferedLoadStaysLoadedThroughLastRetry() {
        press(LOAD_MODIFIER);
        advance();
        press(SKILL_B);
        advance();
        release(LOAD_MODIFIER);
        for (int i = 0; i < 5; i++) advance();
        ready = true;
        advance();
        assertEquals(List.of("SKILL_B/true"), accepted);
    }

    @Test
    void pressingBumperDuringRecoveryWaitCannotConvertOrCancelCast() {
        press(SKILL_X);
        advance();
        press(LOAD_MODIFIER);
        press(SKILL_SELECT_TUCK);
        advance();
        ready = true;
        advance();
        assertEquals(List.of("SKILL_X/false"), accepted);
    }

    @Test
    void expiresAfterSixRetriesAndClearsOnExit() {
        press(EXECUTE_BURST);
        advance();
        for (int i = 0; i < 6; i++) advance();
        ready = true;
        advance();
        assertTrue(accepted.isEmpty());
        ready = false;
        press(SKILL_X);
        advance();
        buffer.clear();
        ready = true;
        advance();
        assertTrue(accepted.isEmpty());
    }
}
