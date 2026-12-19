package com.silverignis.systems.combat.event;

import com.silverignis.skills.Skill;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.systems.combat.Combatant;

public final class DamageEvent {

    public enum Source {SKILL, STATUS, PANEL, UNKNOWN }

    public final Combatant source;
    public final Combatant target;
    public final Source sourceTag;
    public final Skill originalSkill;
    /** Present for damage produced by a specific status tick or trigger. */
    public final StatusType sourceStatus;
    /** Lower bound after defense, before reactions and remaining HP limit the hit. */
    public final int minimumAfterDefense;
    public int amount;
    /** A multi-hit skill sends its full damage and which part this is; the split happens after defense. */
    public int part = 0;
    public int parts = 1;

    /** Actual HP lost after clamping, before reactive triggers. */
    public int resolved;

    public DamageEvent(Combatant source, Combatant target, int amount, Source sourceTag, Skill originalSkill){
        this(source, target, amount, sourceTag, originalSkill, null, 1);
    }

    public static DamageEvent fromStatus(Combatant target, int amount, StatusType type) {
        return new DamageEvent(null, target, amount, Source.STATUS, null, type, 1);
    }

    public static DamageEvent fromStatus(Combatant target, int amount, StatusType type, int minimumAfterDefense) {
        if (minimumAfterDefense < 1 || minimumAfterDefense > amount)
            throw new IllegalArgumentException("Invalid damage floor");
        return new DamageEvent(null, target, amount, Source.STATUS, null, type, minimumAfterDefense);
    }

    private DamageEvent(Combatant source, Combatant target, int amount, Source sourceTag,
                        Skill originalSkill, StatusType sourceStatus,
                        int minimumAfterDefense) {
        this.minimumAfterDefense = minimumAfterDefense;
        this.sourceStatus = sourceStatus;
        this.source = source;
        this.target = target;
        this.amount = amount;
        this.sourceTag = sourceTag;
        this.originalSkill = originalSkill;
    }
}
