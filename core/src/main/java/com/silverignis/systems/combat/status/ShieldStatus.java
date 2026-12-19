package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.*;
import com.silverignis.systems.combat.event.DamageEvent;

public class ShieldStatus extends TimedStatus {

    public ShieldStatus() { super(StatusType.SHIELD, Lifetime.PERSISTENT, 0f); }

    public ShieldStatus(float duration) {
        super(StatusType.SHIELD, duration, 0f);
    }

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
