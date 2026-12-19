package com.silverignis.skills.catalog;

import com.silverignis.components.Team;
import com.silverignis.entities.Battlefield;
import com.silverignis.entities.Battlefield.PanelType;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.elements.Element;
import com.silverignis.skills.instances.AuraInstance;
import com.silverignis.systems.combat.Combatant;

public final class Overgrowth extends AuraInstance {

    public static Skill define() {
        return Skill.builder()
            .id("overgrowth")
            .displayName("Overgrowth")
            .description("The nearest column behind you\nthat isn't Nature becomes Nature.")
            .icon(SkillCatalog.icon("skills/overgrowth.png"))
            .shape(Skill.Shape.AURA)
            .element(Element.NATURE)
            .cooldownTurns(2)
            .manaCost(1)
            .instance(Overgrowth::new)
            .build();
    }

    private Overgrowth(Skill def, Combatant caster) { super(def, caster); }

    @Override
    protected boolean applyEffectsTo(Combatant target, SkillContext ctx) {
        if (!super.applyEffectsTo(target, ctx)) return false;
        Battlefield board = ctx.battleState.battlefield;
        int back = target.getTeam() == Team.PLAYER ? -1 : 1;
        int col = firstBareColumn(board, target.getCol(), target.getRow(), back);
        if (col >= 0) board.setColumn(col, PanelType.NATURE);
        return true;
    }

    /** First column behind {@code col} whose tile in {@code row} isn't Nature, or -1 at the grid edge. */
    static int firstBareColumn(Battlefield board, int col, int row, int back) {
        for (int c = col + back; c >= 0 && c < Battlefield.COLS; c += back) {
            if (board.getPanel(c, row) != PanelType.NATURE) return c;
        }
        return -1;
    }
}
