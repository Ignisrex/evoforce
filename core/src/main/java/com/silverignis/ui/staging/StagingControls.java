package com.silverignis.ui.staging;

import com.silverignis.input.GameAction;
import com.silverignis.input.InputPrompts;
import com.silverignis.ui.staging.StagingNavigator.Modal;
import com.silverignis.ui.staging.StagingNavigator.Zone;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.input.GameAction.*;

/** Describes the actions accepted by the current focus, without consuming input. */
public final class StagingControls {
    public record Hint(String keys, String action) {}

    public record StackFocus(String tail, boolean atTop, boolean atBottom) {}

    private StagingControls() {}

    public static List<Hint> hints(InputPrompts prompts, Zone zone, Modal modal, boolean tucked,
                                  int handSize, boolean undoable, StackFocus stack) {
        List<Hint> hints = new ArrayList<>();
        if (tucked) return List.of(key(prompts, SKILL_SELECT_TUCK, "Return to staging"));
        if (modal == Modal.COMMIT || modal == Modal.CANCEL) {
            hints.add(new Hint(pair(prompts, MOVE_LEFT, MOVE_RIGHT), "Choose"));
            hints.add(key(prompts, SKILL_SELECT_CONFIRM, "Confirm"));
            hints.add(key(prompts, SKILL_SELECT_CANCEL, "Keep editing"));
        } else if (modal == Modal.TRAITS || modal == Modal.EFFECTS) {
            if (modal == Modal.EFFECTS) hints.add(new Hint(pair(prompts, MOVE_LEFT, MOVE_RIGHT), "Combatant"));
            hints.add(new Hint(pair(prompts, MOVE_UP, MOVE_DOWN), "Browse"));
            hints.add(key(prompts, modal == Modal.EFFECTS ? SKILL_SELECT_UNDO : SKILL_SELECT_CONFIRM, "Close"));
        } else {
            switch (zone) {
                case HAND, DETAIL -> {
                    if (zone == Zone.HAND && handSize > 1)
                        hints.add(new Hint(pair(prompts, MOVE_LEFT, MOVE_RIGHT), "Browse"));
                    if (handSize > 0) hints.add(new Hint(prompts.label(SKILL_X) + " " + prompts.label(SKILL_Y)
                        + " " + prompts.label(SKILL_B), "Assign"));
                    if (zone == Zone.HAND) hints.add(key(prompts, MOVE_UP, "Details"));
                    else {
                        hints.add(key(prompts, MOVE_UP, "Traits"));
                        hints.add(key(prompts, MOVE_RIGHT, "Stacks"));
                    }
                    if (undoable) hints.add(key(prompts, SKILL_SELECT_UNDO, "Undo"));
                    if (zone == Zone.HAND) hints.add(key(prompts, SKILL_SELECT_CANCEL, "Leave"));
                    hints.add(key(prompts, SKILL_SELECT_CONFIRM, "Confirm"));
                }
                case STACKS -> {
                    hints.add(new Hint(pair(prompts, MOVE_LEFT, MOVE_RIGHT), "Stacks"));
                    if (stack.atTop()) hints.add(key(prompts, MOVE_UP, "Effects"));
                    if (!stack.atTop() && !stack.atBottom())
                        hints.add(new Hint(pair(prompts, MOVE_UP, MOVE_DOWN), "Inspect"));
                    else if (!stack.atBottom()) hints.add(key(prompts, MOVE_DOWN, "Inspect"));
                    else if (!stack.atTop()) hints.add(key(prompts, MOVE_UP, "Inspect"));
                    if (stack.tail() != null) hints.add(key(prompts, SKILL_SELECT_UNDO, "Undo " + stack.tail()));
                    hints.add(key(prompts, SKILL_SELECT_CONFIRM, "Confirm"));
                }
                case OPERATOR -> {
                    hints.add(key(prompts, MOVE_RIGHT, "Effects"));
                    hints.add(key(prompts, SKILL_SELECT_CONFIRM, "Inspect traits"));
                }
                case EFFECTS -> {
                    hints.add(key(prompts, MOVE_LEFT, "Traits"));
                    hints.add(key(prompts, MOVE_DOWN, "Stacks"));
                    hints.add(key(prompts, SKILL_SELECT_CONFIRM, "Inspect effects"));
                }
            }
        }
        hints.add(key(prompts, SKILL_SELECT_TUCK, "View field"));
        return List.copyOf(hints);
    }

    private static Hint key(InputPrompts prompts, GameAction action, String label) {
        return new Hint(prompts.label(action), label);
    }

    private static String pair(InputPrompts prompts, GameAction a, GameAction b) {
        return prompts.label(a) + "/" + prompts.label(b);
    }
}
