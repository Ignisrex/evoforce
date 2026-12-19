package com.silverignis.screens.state;

import com.silverignis.input.GameAction;
import com.silverignis.input.InputEvent;
import com.silverignis.input.InputFrame;

import static com.silverignis.input.GameAction.*;

/** One refused press gets twelve more ticks outside hitstop. Capture the modifier at the slot edge, even within a tick. */
final class CombatInputBuffer {
    private static final int RETRY_TICKS = 12;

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

    void accept(InputFrame frame, boolean inHitstop) {
        boolean loading = frame.heldBefore().contains(LOAD_MODIFIER);
        // Guard is resolved after accept, so keep the last retry visible through that tick.
        if (remaining == 0) clear();
        boolean freshPress = false;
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
            freshPress = true;
            if (handler.perform(action, loading)) {
                clear();
            } else {
                pending = action;
                pendingLoad = loading;
                remaining = RETRY_TICKS;
            }
        }
        if (!freshPress && pending != null && !inHitstop) {
            remaining--;
            if (handler.perform(pending, pendingLoad)) clear();
        }
    }
}
