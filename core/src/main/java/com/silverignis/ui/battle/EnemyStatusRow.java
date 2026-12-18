package com.silverignis.ui.battle;

import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.StatusType;

import static com.silverignis.systems.combat.StatusType.*;

/** Fixed tactical priority. Only eligible icons contribute to overflow. */
final class EnemyStatusRow {
    private static final StatusType[] ORDER = {
        CONDUCTIVE, FREEZE, COMBUSTION, POISON,
        POWER_UP, MAGIC_UP, GRAVITY, VENOM, FROSTBITE,
        BURN, REGEN, SAP, MIASMA
    };
    final StatusType[] visible = new StatusType[3];
    int count;
    int overflow;

    void refresh(StatusContainer statuses) {
        count = overflow = 0;
        for (var type : ORDER) {
            if (!statuses.has(type)) continue;
            if (type == FREEZE && statuses.get(type).blocksCasting()) continue;
            if (count < visible.length) visible[count++] = type;
            else overflow++;
        }
    }
}
