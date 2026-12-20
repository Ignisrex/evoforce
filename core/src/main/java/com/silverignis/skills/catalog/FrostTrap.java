package com.silverignis.skills.catalog;

import com.silverignis.skills.Skill;
import com.silverignis.skills.ZoneConfig;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.elements.Element;
import com.silverignis.systems.combat.StatusType;

public final class FrostTrap {

    private FrostTrap() {}

    public static Skill define() {
        return builder().icon(SkillCatalog.icon("skills/frost_trap.png")).build();
    }

    static Skill.Builder builder() {
        return Skill.builder()
            .id("frost_trap")
            .displayName("Frost Trap")
            .description("Trap the tile ahead for 5 seconds. The first foe triggers damage and 3 seconds of Frozen. Bypasses guard.")
            .shape(Skill.Shape.ZONE)
            .element(Element.ICE)
            .cooldownTurns(1)
            .manaCost(2)
            .shapeConfig(ZoneConfig.trap(5f))
            .hit(6, 3)
            .effect(Effect.damage(5))
            .effect(Effect.stacks(StatusType.FREEZE, 3));
    }
}
