package com.silverignis.systems.combat.status;

import com.silverignis.entities.Battlefield;
import com.silverignis.particles.Anchor;
import com.silverignis.particles.Channel;
import com.silverignis.particles.Drive;
import com.silverignis.particles.Vfx;
import com.silverignis.skills.elements.Element;
import com.silverignis.systems.combat.*;
import com.silverignis.systems.combat.event.DamageEvent;

public class ConductiveStatus extends TimedStatus {

    public static final int BONUS_DMG = 15;

    private boolean primed;

    public ConductiveStatus() { super(StatusType.CONDUCTIVE, Lifetime.PERSISTENT, .1f); }

    public ConductiveStatus(float duration) {
        super(StatusType.CONDUCTIVE, duration, 0.1f);
    }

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
    protected void onTick(StatusContext ctx) {
        if (!primed) return;
        expire();
        int col = ctx.owner().getCol(), row = ctx.owner().getRow();
        ctx.damageOwner(type, BONUS_DMG);
        ctx.battlefield().setPanel(col, row, Battlefield.PanelType.LIGHTNING);
        Vfx.conductiveZap().play(ctx.particles(),
            Anchor.at(Battlefield.floorX(col), 0.4f, Battlefield.floorZ(row)),
            Drive.FULL, Channel.COMBAT);
    }
}
