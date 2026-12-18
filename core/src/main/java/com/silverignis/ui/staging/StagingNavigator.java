package com.silverignis.ui.staging;

import com.silverignis.input.GameAction;
import com.silverignis.skills.slots.SlotKey;

import java.util.function.ToIntFunction;

/** Spatial navigation and modal capture. Gameplay changes are returned as commands. */
public final class StagingNavigator {
    public enum Zone { HAND, DETAIL, STACKS, OPERATOR, EFFECTS }
    public enum Modal { NONE, TRAITS, EFFECTS, COMMIT, CANCEL }
    public enum Command { NONE, ASSIGN_X, ASSIGN_Y, ASSIGN_B, UNDO_LAST, UNDO_SLOT, COMMIT, CANCEL }

    private static final SlotKey[] SLOTS = SlotKey.values();
    private Zone zone = Zone.HAND;
    private Modal modal = Modal.NONE;
    private int handIndex;
    private int slotIndex;
    private int stackDepth;
    private final ToIntFunction<SlotKey> stackSize;

    private final int subjectCount;
    private int subjectIndex;
    public int subjectIndex() { return subjectIndex; }

    public StagingNavigator(ToIntFunction<SlotKey> stackSize) {
        this(stackSize, 1);
    }

    public StagingNavigator(ToIntFunction<SlotKey> stackSize, int subjectCount) {
        this.subjectCount = subjectCount;
        this.stackSize = stackSize;
    }

    /** Read the live draft so a second input in the same frame sees the new tail. */
    public int depth() {
        return Math.min(stackDepth, Math.max(0, stackSize.applyAsInt(slot()) - 1));
    }
    private int inspectionIndex;
    private boolean rightChoice;
    private boolean tucked;

    public Zone zone() { return zone; }
    public Modal modal() { return modal; }
    public int handIndex() { return handIndex; }
    public int slotIndex() { return slotIndex; }
    public SlotKey slot() { return SLOTS[slotIndex]; }
    public int inspectionIndex() { return inspectionIndex; }
    public boolean rightChoice() { return rightChoice; }
    public boolean tucked() { return tucked; }

    public void clampHand(int size) {
        handIndex = Math.clamp(handIndex, 0, Math.max(0, size - 1));
    }

    public Command press(GameAction action, int handSize, int inspectionCount) {
        if (action == GameAction.SKILL_SELECT_TUCK) {
            tucked = !tucked;
            return Command.NONE;
        }
        if (tucked) return Command.NONE;
        if (modal != Modal.NONE) return modalInput(action, inspectionCount);

        boolean fromHand = zone == Zone.HAND || zone == Zone.DETAIL;
        switch (action) {
            case MOVE_UP -> {
                if (zone == Zone.STACKS && depth() == 0) zone = Zone.EFFECTS;
                else if (zone == Zone.STACKS) stackDepth = depth() - 1;
                else if (zone == Zone.HAND) zone = Zone.DETAIL;
                else if (zone == Zone.DETAIL) zone = Zone.OPERATOR;
            }
            case MOVE_DOWN -> {
                if (zone == Zone.STACKS && depth() + 1 < stackSize.applyAsInt(slot())) stackDepth = depth() + 1;
                else if (zone == Zone.EFFECTS) {
                    zone = Zone.STACKS;
                    stackDepth = 0;
                } else if (zone == Zone.OPERATOR) zone = Zone.DETAIL;
                else zone = Zone.HAND;
            }
            case MOVE_LEFT, MOVE_RIGHT -> {
                int direction = action == GameAction.MOVE_LEFT ? -1 : 1;
                switch (zone) {
                    case HAND -> {
                        handIndex += direction;
                        clampHand(handSize);
                    }
                    case STACKS -> {
                        if (direction < 0 && slotIndex == 0) zone = Zone.DETAIL;
                        else {
                            int previous = depth();
                            slotIndex = Math.clamp(slotIndex + direction, 0, SLOTS.length - 1);
                            stackDepth = Math.min(previous, Math.max(0, stackSize.applyAsInt(slot()) - 1));
                        }
                    }
                    case OPERATOR -> { if (direction > 0) zone = Zone.EFFECTS; }
                    case EFFECTS -> { if (direction < 0) zone = Zone.OPERATOR; }
                    case DETAIL -> {
                        if (direction > 0) {
                            zone = Zone.STACKS;
                            slotIndex = 0;
                            stackDepth = 0;
                        }
                    }
                }
            }
            case SKILL_X -> { if (fromHand) return Command.ASSIGN_X; }
            case SKILL_Y -> { if (fromHand) return Command.ASSIGN_Y; }
            case SKILL_B -> { if (fromHand) return Command.ASSIGN_B; }
            case SKILL_SELECT_UNDO -> {
                if (zone == Zone.STACKS) return Command.UNDO_SLOT;
                if (fromHand) return Command.UNDO_LAST;
            }
            case SKILL_SELECT_CONFIRM -> {
                modal = switch (zone) {
                    case OPERATOR -> Modal.TRAITS;
                    case EFFECTS -> Modal.EFFECTS;
                    default -> Modal.COMMIT;
                };
                inspectionIndex = 0;
                subjectIndex = 0;
                rightChoice = false;
            }
            case SKILL_SELECT_CANCEL -> {
                if (zone != Zone.HAND) {
                    zone = Zone.HAND;
                    return Command.NONE;
                }
                modal = Modal.CANCEL;
                rightChoice = false; // Keep editing is on the left in the leave dialog.
            }
            default -> {}
        }
        return Command.NONE;
    }

    private Command modalInput(GameAction action, int inspectionCount) {
        if (modal == Modal.EFFECTS) {
            if (action == GameAction.SKILL_SELECT_UNDO) {
                modal = Modal.NONE;
                return Command.NONE;
            }
            if (action == GameAction.MOVE_LEFT || action == GameAction.MOVE_RIGHT) {
                int next = Math.clamp(subjectIndex + (action == GameAction.MOVE_RIGHT ? 1 : -1), 0, subjectCount - 1);
                if (next != subjectIndex) inspectionIndex = 0;
                subjectIndex = next;
                return Command.NONE;
            }
        }
        if (modal == Modal.TRAITS || modal == Modal.EFFECTS) {
            switch (action) {
                case MOVE_UP, MOVE_LEFT -> inspectionIndex = Math.max(0, inspectionIndex - 1);
                case MOVE_DOWN, MOVE_RIGHT -> inspectionIndex = Math.min(inspectionIndex + 1, Math.max(0, inspectionCount - 1));
                case SKILL_SELECT_CANCEL, SKILL_SELECT_CONFIRM -> modal = Modal.NONE;
                default -> {}
            }
            return Command.NONE;
        }
        switch (action) {
            case MOVE_LEFT, MOVE_RIGHT -> rightChoice = action == GameAction.MOVE_RIGHT;
            case SKILL_SELECT_CANCEL -> modal = Modal.NONE;
            case SKILL_SELECT_CONFIRM -> {
                if (modal == Modal.COMMIT && !rightChoice) return Command.COMMIT;
                if (modal == Modal.CANCEL && rightChoice) return Command.CANCEL;
                modal = Modal.NONE;
            }
            default -> {}
        }
        return Command.NONE;
    }
}
