package com.silverignis.input;

import com.silverignis.skills.slots.SlotKey;

import java.util.EnumMap;

/** Presentation only. Reading a prompt never drains the input queue. */
public final class InputPrompts {
    private final InputManager input;
    private final EnumMap<GameAction, String> keyboard = new EnumMap<>(GameAction.class);

    public InputPrompts(InputManager input) {
        this.input = input;
        for (GameAction action : GameAction.values()) {
            keyboard.put(action, KeyboardInputSource.label(action));
        }
    }

    public InputDevice device() { return input.activeDevice(); }

    public String slot(SlotKey key) {
        return label(switch (key) {
            case X -> GameAction.SKILL_X;
            case Y -> GameAction.SKILL_Y;
            case B -> GameAction.SKILL_B;
        });
    }

    public String label(GameAction action) {
        if (input.activeDevice() == InputDevice.KEYBOARD) return keyboard.get(action);
        return switch (action) {
            case MOVE_UP -> "UP";
            case MOVE_DOWN -> "DOWN";
            case MOVE_LEFT -> "LEFT";
            case MOVE_RIGHT -> "RIGHT";
            case ATTACK_BASIC, SKILL_SELECT_CONFIRM -> "A";
            case GUARD -> "LB";
            case LOAD_MODIFIER -> "RB";
            case EXECUTE_BURST -> "RT";
            case SKILL_X -> "X";
            case SKILL_Y -> "Y";
            case SKILL_B -> "B";
            case SKILL_SELECT_CANCEL -> "VIEW";
            case SKILL_SELECT_UNDO -> "LB";
            case SKILL_SELECT_TUCK -> "RB";
            case MENU_OPEN -> "LT";
        };
    }
}
