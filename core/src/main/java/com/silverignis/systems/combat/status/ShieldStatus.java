package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;
import com.silverignis.systems.combat.event.DamageEvent;

public class ShieldStatus extends Status {

    public ShieldStatus() { super(StatusType.SHIELD); }

    @Override
    protected void onApply(StatusContext ctx) {
        listen(ctx, Trigger.ON_DAMAGE_TAKEN_PRE, ev -> {
            DamageEvent dmg = (DamageEvent) ev.payload;
            if(dmg.sourceTag == DamageEvent.Source.STATUS || dmg.sourceTag == DamageEvent.Source.PANEL) return;
            dmg.amount = 0;
            expire();
        });
    }
}
