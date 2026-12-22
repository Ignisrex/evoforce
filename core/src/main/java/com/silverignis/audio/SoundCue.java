package com.silverignis.audio;

public enum SoundCue {

    // Mana
    MANA_READY,
    MANA_FULL,

    // Health
    HEALTH_LOW,
    HEALTH_CRITICAL,

    PLAYER_DAMAGED,
    ENEMY_DAMAGED,
    PLAYER_DOT,
    ENEMY_DOT,
    ENEMY_DEATH,
    STRIKE_WARNING,
    COMBAT_RESUME,

    // Guard
    GUARD_RAISE,
    GUARD_BLOCK,
    GUARD_PARRY,
    GUARD_BREAK,

    // Interface
    UI_NAVIGATE,
    UI_CONFIRM,
    UI_CANCEL,
    UI_REJECT,

    // Skill selection
    STAGE_OPEN,
    STAGE_NAVIGATE,
    STAGE_TAP,
    HAND_NAVIGATE,
    CARD_SLIDE,
    STAGE_SELECT,
    STAGE_REMOVE,
    STAGE_CONFIRM,
    STAGE_PASS,
    FIELD_VIEW,
    FIELD_RETURN,

    BURST_LOAD,
    BURST_RELEASE,
    REWARD_NAVIGATE,
    REWARD_CLAIM,
    REWARD_REVEAL,
    VICTORY,
    DEFEAT
}
