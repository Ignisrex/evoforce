package com.silverignis.skills.catalog;

import com.silverignis.skills.Skill;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.elements.Element;
import com.silverignis.systems.combat.StatusType;

public final class PowerUp {

    private PowerUp() {}

    public static Skill define() {
        return Skill.builder()
            .id("power_up")
            .displayName("Power Up")
            .description("Triple your physical power for 3 turns.")
            .icon(SkillCatalog.icon("skills/power_up.png"))
            .shape(Skill.Shape.AURA)
            .element(Element.NONE)
            .cooldownTurns(3)
            .manaCost(1)
            .effect(Effect.turns(StatusType.POWER_UP, 3))
            .build();
    }
}
