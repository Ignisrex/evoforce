package com.silverignis.ui.staging;

import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.systems.combat.status.*;
import com.silverignis.ui.components.StatusReadout;

import java.util.ArrayList;
import java.util.List;

/** Read once at menu entry. Only the draft reservation can change while the battle is paused. */
public record StatusDetails(StatusType type, int stacks, float remaining, Status.Lifetime lifetime, String description) {
    public static List<StatusDetails> capture(StatusContainer statuses) {
        List<StatusDetails> entries = new ArrayList<>();
        if (statuses.has(StatusType.CHILL)) entries.add(from(statuses.get(StatusType.CHILL)));
        for (boolean beneficial : new boolean[]{false, true}) {
            for (StatusType type : StatusType.values()) {
                if (type != StatusType.CHILL && type.isBeneficial() == beneficial && statuses.has(type)) {
                    entries.add(from(statuses.get(type)));
                }
            }
        }
        return List.copyOf(entries);
    }

    public String name() {
        return type.name().replace('_', ' ');
    }

    public String summary(int reserved) {
        if (type == StatusType.FREEZE) return stacks + " / " + FreezeStatus.FREEZE_THRESHOLD;
        if (type == StatusType.COMBUSTION) return stacks + " / " + CombustionStatus.DETONATE_THRESHOLD;
        if (lifetime == Status.Lifetime.TURNS) return stacks + "T";
        if (lifetime == Status.Lifetime.PERSISTENT) return "ACTIVE";
        if (type == StatusType.CHILL && reserved >= stacks) return "RESERVED";
        if (stacks > 0) return "x" + (type == StatusType.CHILL ? stacks - reserved : stacks);
        return StatusReadout.time(remaining);
    }

    public String reading(int reserved) {
        if (type == StatusType.FREEZE || type == StatusType.COMBUSTION) return summary(reserved) + " STACKS";
        if (lifetime == Status.Lifetime.TURNS) return stacks + (stacks == 1 ? " TURN LEFT" : " TURNS LEFT");
        if (lifetime == Status.Lifetime.PERSISTENT) return "UNTIL TRIGGERED";
        if (type == StatusType.CHILL) return (stacks - reserved) + " AVAILABLE   /   " + reserved + " RESERVED";
        if (lifetime == Status.Lifetime.STACKS)
            return stacks + (stacks == 1 ? " STACK" : " STACKS");
        String time = StatusReadout.time(remaining) + " LEFT";
        return stacks > 0 ? "x" + stacks + "   /   " + time : time;
    }

    static StatusDetails from(Status status) {
        String text = switch (status.getType()) {
            case CHILL -> "Each stack saves 1 MP when staging an ice skill. Undo releases reserved stacks. Only committing spends them.";
            case BURN -> "Lose one stack each second and take 5 damage. Healing is halved.";
            case STUN -> "You cannot move, attack or cast skills until the stun ends.";
            case FROZEN -> "You cannot move, attack or cast skills until you thaw.";
            case FREEZE -> "At 3 stacks you freeze for 3 seconds and cannot move, attack or cast skills.";
            case GRAVITY -> "Your next movement attempt fails and clears this effect.";
            case CONDUCTIVE -> "The next lightning skill that hits you deals " + ConductiveStatus.BONUS_DMG + " extra damage and electrifies your tile.";
            case COMBUSTION -> "At " + CombustionStatus.DETONATE_THRESHOLD + " stacks you take "
                + CombustionStatus.EXPLOSION_DMG + " damage and your tile catches fire.";
            case POISON -> "Each second you take 3 damage per stack, then lose one stack.";
            case VENOM -> "Take " + VenomStatus.DMG_PER_CAST + " damage and lose one stack per cast, including basic attacks and each burst skill.";
            case FROSTBITE -> "Take " + FrostbiteStatus.DMG_PER_MOVE + " damage and lose one stack per step or skill dash. Forced movement and returns are exempt.";
            case MIASMA -> "At turn end, take 4 damage per distinct negative effect, including Miasma. Defense cannot reduce the total below 4.";
            case SAP -> "Each second one stack heals the caster for " + SapStatus.HEAL_PER_TICK + " HP and you lose 1 MP if available.";
            case METABOLIZE -> "Each second one stack restores " + MetabolizeStatus.MANA_PER_TICK + " MP. Stacks are consumed even at full mana.";
            case REGEN -> "One stack triggers every half second. The next restores " + ((RegenStatus) status).healPerTick() + " HP.";
            case SHIELD -> "Block the next hit. Damage from status effects and tiles bypasses the shield.";
            case POWER_UP -> "Your physical power is tripled. Skills that scale with power benefit.";
            case MAGIC_UP -> "Your magic is tripled. Skills that scale with magic benefit.";
        };
        return new StatusDetails(status.getType(), status.stacks(), status.getRemaining(), status.lifetime(), text);
    }
}
