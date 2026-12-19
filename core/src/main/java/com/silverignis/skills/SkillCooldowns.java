package com.silverignis.skills;

/** Per-caster availability. A tracker listens only to the clock it uses. */
public interface SkillCooldowns {
    void start(Skill skill);
    boolean isOnCooldown(Skill skill);
    void clear();

    default void onTurnStart(int turn) {}
    default void elapse(double combatSeconds) {}
}
