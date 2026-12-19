package com.silverignis.skills;

import java.util.HashMap;
import java.util.Map;

/** Skip N subsequent hands. A 1T skill used on turn 1 returns to the draw pool on turn 3. */
public final class PlayerCooldowns implements SkillCooldowns {
    private final Map<String, Integer> readyOnTurn = new HashMap<>();
    private int currentTurn;

    @Override public void onTurnStart(int turn) {
        currentTurn = turn;
    }

    @Override public void start(Skill skill) {
        int turns = skill.getCooldownTurns();
        if (turns > 0) readyOnTurn.put(skill.getId(), currentTurn + turns + 1);
    }

    @Override public boolean isOnCooldown(Skill skill) {
        return currentTurn < readyOnTurn.getOrDefault(skill.getId(), 0);
    }

    @Override public void clear() {
        readyOnTurn.clear();
    }
}
