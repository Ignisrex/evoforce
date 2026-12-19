package com.silverignis.skills;

import java.util.HashMap;
import java.util.Map;

/** Each cast gets its full recovery interval, regardless of when the player opens staging. */
public final class EnemyCooldowns implements SkillCooldowns {
    private static final double SECONDS_PER_TURN = 6.0;
    private final Map<String, Double> readyAt = new HashMap<>();
    private double recoverySeconds;

    @Override public void elapse(double combatSeconds) {
        recoverySeconds += combatSeconds;
    }

    @Override public void start(Skill skill) {
        int turns = skill.getCooldownTurns();
        if (turns > 0) readyAt.put(skill.getId(), recoverySeconds + turns * SECONDS_PER_TURN);
    }

    @Override public boolean isOnCooldown(Skill skill) {
        return recoverySeconds < readyAt.getOrDefault(skill.getId(), 0.0);
    }

    @Override public void clear() {
        readyAt.clear();
        recoverySeconds = 0.0;
    }
}
