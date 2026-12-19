package com.silverignis.skills.catalog;

import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.StrikeConfig;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.elements.Element;
import com.silverignis.skills.instances.StrikeInstance;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.event.HealEvent;

public final class VerdantFang extends StrikeInstance {

    private static final Keywords.Cultivate CULTIVATE = new Keywords.Cultivate(3);
    private static final int HEAL_PER_HIT = 6;

    private boolean counted;
    private boolean cultivated;

    public static Skill define() {
        return Skill.builder()
            .id("verdant_fang")
            .displayName("Verdant Fang")
            .description("Dash up to 2 tiles and bite.\nCultivate " + CULTIVATE.threshold() + ": dash up to 3 tiles and heal 6 HP per hit.")
            .icon(SkillCatalog.icon("skills/verdant_fang.png"))
            .shape(Skill.Shape.STRIKE)
            .element(Element.NATURE)
            .cooldownTurns(1)
            .condition(CULTIVATE)
            .manaCost(1)
            .powerScale(0.8f)
            .shapeConfig(new StrikeConfig(2, 1).whenCultivated(3))
            .effect(Effect.damage(18))
            .instance(VerdantFang::new)
            .build();
    }

    private VerdantFang(Skill def, Combatant caster) { super(def, caster); }

    @Override
    public void update(float delta, SkillContext ctx) {
        if (!counted) {
            counted = true;
            cultivated = CULTIVATE.recordCast(ctx.skillVars, combatant, def.getId());
        }
        super.update(delta, ctx);
    }

    @Override
    protected boolean applyEffectsTo(Combatant target, SkillContext ctx) {
        if (!super.applyEffectsTo(target, ctx)) return false;
        if (cultivated) ctx.damageSystem.heal(new HealEvent(combatant, HEAL_PER_HIT));
        return true;
    }
}
