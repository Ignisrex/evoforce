package com.silverignis.systems.combat.status;

import com.silverignis.entities.Battlefield;
import com.silverignis.skills.elements.Element;
import com.silverignis.systems.combat.*;
import com.silverignis.systems.combat.event.DamageEvent;

public class ConductiveStatus extends Status {

    public static final int BONUS_DMG = 15;

    private boolean primed;

    public ConductiveStatus() { super(StatusType.CONDUCTIVE); }

    @Override
    protected void onApply(StatusContext ctx) {
        listen(ctx, Trigger.ON_DAMAGE_TAKEN, ev -> {
            if (primed) return;
            if (!(ev.payload instanceof DamageEvent d)) return;
            if (d.sourceTag != DamageEvent.Source.SKILL) return;
            if (d.originalSkill == null || d.originalSkill.getElement() != Element.LIGHTNING) return;
            primed = true;
        });
    }

    @Override
    public void tick(StatusContext ctx) {
        if (!primed) return;
        expire();
        int col = ctx.owner().getCol(), row = ctx.owner().getRow();
        ctx.damageOwner(type, BONUS_DMG);
        ctx.battlefield().setPanel(col, row, Battlefield.PanelType.LIGHTNING);
    }
}
