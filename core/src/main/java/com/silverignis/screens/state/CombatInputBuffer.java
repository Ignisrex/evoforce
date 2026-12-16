package com.silverignis.screens.state;

import com.silverignis.input.GameAction;
import com.silverignis.input.InputEvent;
import com.silverignis.input.InputFrame;

import static com.silverignis.input.GameAction.*;

/** One refused press gets six more ticks. Capture the modifier at the slot edge, even within a tick. */
final class CombatInputBuffer {
    private static final int RETRY_TICKS = 6;

    @FunctionalInterface
    interface Handler {
        boolean perform(GameAction action, boolean load);
    }

    private final Handler handler;
    private GameAction pending;
    private boolean pendingLoad;
    private int remaining;

    CombatInputBuffer(Handler handler) { this.handler = handler; }

    void clear() { pending = null; }
    boolean freshGuard() { return pending == GUARD; }

    void accept(InputFrame frame) {
        boolean loading = frame.heldBefore().contains(LOAD_MODIFIER);
        if (pending != null && (handler.perform(pending, pendingLoad) || --remaining == 0)) clear();
        for (InputEvent event : frame.events()) {
            boolean pressed = event.type() == InputEvent.Type.PRESSED;
            GameAction action = event.action();
            if (action == LOAD_MODIFIER) {
                loading = pressed;
                continue;
            }
            if (!pressed) continue;
            // Bumpers and A also publish staging-only actions. They must not erase a combat press.
            switch (action) {
                case MENU_OPEN, SKILL_SELECT_TUCK, SKILL_SELECT_CONFIRM, SKILL_SELECT_UNDO, SKILL_SELECT_CANCEL -> {
                    continue;
                }
                default -> { }
            }
            if (handler.perform(action, loading)) {
                clear();
            } else {
                pending = action;
                pendingLoad = loading;
                remaining = RETRY_TICKS;
            }
        }
    }
}
