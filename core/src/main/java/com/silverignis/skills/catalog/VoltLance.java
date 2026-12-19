package com.silverignis.skills.catalog;

import com.silverignis.entities.Battlefield;
import com.silverignis.skills.ProjectileConfig;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.elements.Element;
import com.silverignis.skills.instances.ProjectileInstance;
import com.silverignis.skills.keywords.Keywords;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.status.StunStatus;

public final class VoltLance extends ProjectileInstance {

    private static final Keywords.Overcharge OVERCHARGE = new Keywords.Overcharge(4);
    private static final float STUN_SECONDS = 1.5f;

    public static Skill define() {
        return Skill.builder()
            .id("volt_lance")
            .displayName("Volt Lance")
            .description("Hurl a crackling spear down the row.\nOvercharge " + OVERCHARGE.turn() + ": the lance applies Stun and electrifies the ground.")
            .icon(SkillCatalog.icon("skills/volt_lance.png"))
            .shape(Skill.Shape.PROJECTILE)
            .element(Element.LIGHTNING)
            .cooldownTurns(2)
            .condition(OVERCHARGE)
            .manaCost(1)
            .magicScale(0.6f)
            .shapeConfig(ProjectileConfig.straight(13f))
            .effect(Effect.damage(20))
            .instance(VoltLance::new)
            .build();
    }

    private VoltLance(Skill def, Combatant caster) { super(def, caster); }

    @Override
    protected boolean applyEffectsTo(Combatant target, SkillContext ctx) {
        if (!super.applyEffectsTo(target, ctx)) return false;
        if (OVERCHARGE.activeOn(castInfo.turn())) {
            target.getStatusContainer().apply(
                new StunStatus(STUN_SECONDS));
            ctx.battleState.battlefield.setPanel(target.getCol(), target.getRow(),
                Battlefield.PanelType.LIGHTNING);
            fireImpact(Battlefield.floorX(target.getCol()), 0.35f, Battlefield.floorZ(target.getRow()), ctx);
        }
        return true;
    }
}
