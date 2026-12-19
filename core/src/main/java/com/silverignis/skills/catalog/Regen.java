package com.silverignis.skills.catalog;

import com.silverignis.skills.Skill;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.elements.Element;

public final class Regen {

    private Regen() {}

    public static Skill define() {
        return Skill.builder()
            .id("regen")
            .displayName("Regen")
            .description("Restore a small amount of HP over time.")
            .icon(SkillCatalog.icon("skills/regen.png"))
            .shape(Skill.Shape.AURA)
            .element(Element.NONE)
            .cooldownTurns(2)
            .manaCost(1)
            .effect(Effect.regen(4f, 6))
            .build();
    }
}
