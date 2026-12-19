package com.silverignis.skills.catalog;

import com.silverignis.skills.Skill;
import com.silverignis.skills.StrikeConfig;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.elements.Element;

public final class WindStrike {

    private WindStrike() {}

    public static Skill define() {
        return Skill.builder()
            .id("wind_strike")
            .displayName("Wind Strike")
            .description("Dash up to 2 tiles and slash the tile in front.")
            .icon(SkillCatalog.icon("skills/wind_strike.png"))
            .shape(Skill.Shape.STRIKE)
            .element(Element.NONE)
            .cooldownTurns(1)
            .manaCost(1)
            .shapeConfig(new StrikeConfig(2, 1))
            .powerScale(0.5f)
            .effect(Effect.damage(30))
            .build();
    }
}
