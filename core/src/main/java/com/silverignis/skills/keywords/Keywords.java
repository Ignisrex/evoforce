package com.silverignis.skills.keywords;

import com.silverignis.components.Team;
import com.silverignis.skills.CastInfo;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillContext;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.systems.SkillVars;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.systems.combat.status.ChillStatus;

public final class Keywords {

    private Keywords() {}

    /** Immutable parameters shared by cast resolution and read-only previews. */
    public sealed interface Condition permits Overheat, Surge, Overcharge, Cultivate {}

    public record Overheat(int cost) implements Condition {
        public Overheat {
            if (cost <= 0) throw new IllegalArgumentException("Overheat cost must be positive");
        }
    }

    public record Surge(int position) implements Condition {
        public Surge {
            if (position <= 0) throw new IllegalArgumentException("Surge position must be positive");
        }

        public boolean matches(int sequenceIndex) {
            return sequenceIndex == position - 1;
        }
    }

    /** Overheat X: at cast, auto-spend X mana if the caster has it. Player-only —
     *  the pool is the player's. */
    public static boolean overheat(SkillContext ctx, Combatant caster, Overheat condition){
        return caster.getTeam() == Team.PLAYER && ctx.mana.trySpend(condition.cost());
    }

    public static boolean cultivated(Skill skill, SkillVars vars, Combatant caster) {
        return skill.getCondition() instanceof Cultivate growth && growth.ready(vars, caster, skill.getId());
    }

    public record Cultivate(int threshold) implements Condition {
        private static final String COUNTER = "cultivate";

        public Cultivate {
            if (threshold < 1) throw new IllegalArgumentException("Cultivate threshold must be positive");
        }

        public boolean ready(SkillVars vars, Combatant caster, String skillId) {
            return vars.get(caster, skillId, COUNTER, 0) >= threshold - 1;
        }

        public boolean recordCast(SkillVars vars, Combatant caster, String skillId) {
            return vars.inc(caster, skillId, COUNTER) >= threshold;
        }
    }

    /** Virulence X: the target already carries at least X poison stacks. */
    public static boolean virulence(Combatant target, int x){
        Status poison = target.getStatusContainer().get(StatusType.POISON);
        return poison != null && poison.stacks() >= x;
    }

    /** Surge X: this cast resolved as the Xth skill of a loaded sequence (1-based). */
    public static boolean surge(CastInfo cast, Surge condition) {
        return cast.fromSequence() && condition.matches(cast.sequenceIndex());
    }

    private static final String BARGAIN_SPENT = "bargainSpent";

    /** Bargain X: resolved from a sequence, auto-spend X mana and return the card
     *  to the bottom of the slot it came from. The returned copy never bargains
     *  again — its spent mark is consumed by its next cast, whatever kind. */
    public static boolean bargain(SkillContext ctx, Combatant caster, Skill def, CastInfo cast, int cost) {
        String id = def.getId();
        boolean returnedCopy = ctx.skillVars.get(caster, id, BARGAIN_SPENT, 0) == 1;
        if (returnedCopy) ctx.skillVars.set(caster, id, BARGAIN_SPENT, 0);

        if (returnedCopy || !cast.fromSequence()) return false;
        if (caster.getTeam() != Team.PLAYER || !ctx.mana.trySpend(cost)) return false;

        ctx.skillVars.set(caster, id, BARGAIN_SPENT, 1);
        caster.getCaster().getSlots().get(cast.fromSlot()).add(def);
        return true;
    }

    /** Staging entry: bargain-returned cards don't survive the menu — re-acquiring
     *  the skill goes through the hand's normal cooldown and mana costs. */
    public static void expireBargains(SkillVars vars, Combatant caster) {
        for (SlotKey key : SlotKey.values()) {
            caster.getCaster().getSlots().get(key).removeIf(s -> {
                if (vars.get(caster, s.getId(), BARGAIN_SPENT, 0) != 1) return false;
                vars.set(caster, s.getId(), BARGAIN_SPENT, 0);
                return true;
            });
        }
    }

    /** Shared encounter threshold, independent of staging and burst position. */
    public record Overcharge(int turn) implements Condition {
        public Overcharge {
            if (turn < 1) throw new IllegalArgumentException("Overcharge turn must be positive");
        }

        public boolean activeOn(int encounterTurn) { return encounterTurn >= turn; }
    }

    /** Chill X: bank X chill stacks on the caster. Staging spends them to
     *  discount ice cards. */
    public static void chill(SkillContext ctx, Combatant caster, int stacks) {
        if (caster.getTeam() != Team.PLAYER ) return;
        caster.getStatusContainer().apply(new ChillStatus(stacks));
    }

    /** Staging side: chill stacks currently banked. */
    public static int chillStacks(Combatant combatant) {
        Status chill = combatant.getStatusContainer().get(StatusType.CHILL);
        return chill == null ? 0 : chill.stacks();
    }

    /** Staging commit: spend banked stacks. */
    public static void consumeChill(Combatant combatant, int n) {
        if (n<=0) return;
        Status chill = combatant.getStatusContainer().get(StatusType.CHILL);
        if (chill instanceof ChillStatus cs) cs.consume(n);
    }
}
