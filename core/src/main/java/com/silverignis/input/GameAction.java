package com.silverignis.input;

/**
 * Device-agnostic actions the game understands. Any concrete input device
 * (keyboard, gamepad, ...) maps its raw buttons/axes onto one of these.
 *
 * <p>The {@code SKILL_X / SKILL_Y / SKILL_B} actions are dual-purpose by
 * design:
 * <ul>
 *   <li>In {@code PlayState} they fire the front skill of the
 *       corresponding slot.</li>
 *   <li>In {@code SkillSelectState} they assign the highlighted hand skill
 *       to the corresponding slot.</li>
 * </ul>
 * Binding once and switching meaning by state keeps the muscle-memory
 * consistent for the player.
 */
public enum GameAction {
    MOVE_UP,
    MOVE_DOWN,
    MOVE_LEFT,
    MOVE_RIGHT,

    ATTACK_BASIC,

    /** Hold while pressing a slot to reserve the skill in the burst queue. */
    LOAD_MODIFIER,

    /** A press commits the loaded sequence to execution. */
    EXECUTE_BURST,

    /** Slot buttons. Meaning depends on current GameScreenState. */
    SKILL_X,
    SKILL_Y,
    SKILL_B,

    /** Confirm the selected menu action. Locking in a draft drains the whole bar. */
    SKILL_SELECT_CONFIRM,

    /** Close a modal or request confirmation before leaving staging without committing. */
    SKILL_SELECT_CANCEL,

    /** In the staging menu, pull the last-added skill out of the hovered slot. */
    SKILL_SELECT_UNDO,

    /** In the staging menu, tuck/untuck the overlay to view the frozen field. */
    SKILL_SELECT_TUCK,

    /** Held: raise the guard. */
    GUARD,

    /** Held: open the skill staging menu. LT on gamepad, Q on keyboard. */
    MENU_OPEN
}
