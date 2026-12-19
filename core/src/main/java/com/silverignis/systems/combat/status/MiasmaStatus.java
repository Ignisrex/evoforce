package com.silverignis.systems.combat.status;

import com.silverignis.systems.combat.StatusContext;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.systems.combat.event.DamageEvent;

import java.util.Set;

public final class MiasmaStatus extends TurnStatus {
    public static final int DAMAGE_PER_EFFECT = 4;

    public MiasmaStatus(int turns) {
        super(StatusType.MIASMA, turns);
    }

    @Override protected void onTurnEnd(StatusContext ctx, Set<StatusType> active) {
        int damage = 0;
        for (StatusType effect : active) {
            if (!effect.isBeneficial()) damage += DAMAGE_PER_EFFECT;
        }
        ctx.damage().apply(DamageEvent.fromStatus(ctx.owner(), damage, type, DAMAGE_PER_EFFECT));
    }
}
