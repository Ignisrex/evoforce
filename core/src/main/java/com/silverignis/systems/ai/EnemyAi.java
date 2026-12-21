package com.silverignis.systems.ai;

import com.badlogic.gdx.math.MathUtils;
import com.silverignis.components.Direction;
import com.silverignis.skills.ProjectileConfig;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillTargeting;
import com.silverignis.systems.BattleState;
import com.silverignis.systems.CombatSystem;
import com.silverignis.systems.MovementSystem;
import com.silverignis.systems.combat.Combatant;

/**
 * Placeholder AI: a random step every 0.5-1.5s, and every 1.0-2.0s the first
 * off-cooldown deck skill whose shape could plausibly reach the player from the
 * current tile, falling back to the basic attack.
 *
 * Owns its own timers. Both halves used to live apart — the movement clock on
 * {@code Enemy}, the skill choice in {@code PlayState} — which is why an entity
 * had to be handed a MovementSystem to drive itself. Slated for overhaul; keep
 * the logic here so the rewrite can lift it cleanly.
 */
public final class EnemyAi {

    private static final float MIN_MOVE_INTERVAL   = 0.5f;
    private static final float MAX_MOVE_INTERVAL   = 1.5f;
    private static final float MIN_ATTACK_INTERVAL = 1.0f;
    private static final float MAX_ATTACK_INTERVAL = 2.0f;

    /** Enemies face west. */
    private static final int FACING = -1;

    private final Combatant combatant;

    private EnemyIntent intent;
    private int intentAge;
    private float moveTimer;
    private float moveInterval;
    private float attackTimer;
    private float attackInterval;

    public EnemyAi(Combatant combatant) {
        this.combatant = combatant;
        this.moveInterval   = MathUtils.random(MIN_MOVE_INTERVAL, MAX_MOVE_INTERVAL);
        this.attackInterval = MathUtils.random(MIN_ATTACK_INTERVAL, MAX_ATTACK_INTERVAL);
    }

    public Combatant getCombatant() { return combatant; }

    /** Includes the declaration tick before tile warnings. Negative means no committed Strike. */
    public float strikeWarningProgress(float alpha) {
        if (intent == null || !(intent.pattern() instanceof SkillTargeting.StrikeGeometry)) return -1f;
        return (intentAge + alpha) / intent.castTick();
    }

    public void collectWarning(EnemyIntent.Sink sink) {
        if (intent != null) intent.emitWarning(intentAge, sink);
    }

    // Also checked after combat resolution so a hit on the last warning tick wins.
    public boolean cancelIfInvalid() {
        if (intent == null || (combatant.getCol() == intent.col() && combatant.getRow() == intent.row()
            && combatant.isAlive() && combatant.canUse(intent.skill()))) return false;
        resetAttack();
        return true;
    }

    public void update(float delta, BattleState battle, MovementSystem movement, CombatSystem combat) {
        if (cancelIfInvalid() || !combatant.isAlive()) return;
        if (intent != null) {
            if (++intentAge >= intent.castTick()) {
                combat.tryCast(combatant, intent.skill(), intent.pattern());
                resetAttack();
            }
            return;
        }

        attackTimer += delta;
        if (attackTimer >= attackInterval && combatant.getGridMovement().stepProgress() >= 1f) {
            EnemyIntent chosen = pickAction(battle, combat);
            if (chosen != null && combatant.canUse(chosen.skill())) {
                if (chosen.skill().getShape() == Skill.Shape.AURA) {
                    if (combat.tryCast(combatant, chosen.skill())) resetAttack();
                } else {
                    intent = chosen;
                }
                return;
            }
        }

        // No status pre-check: tryGridStep owns the movement gate and refuses
        // on its own, so duplicating it here would only let the two disagree.
        moveTimer += delta;
        if (moveTimer >= moveInterval) {
            moveTimer = 0f;
            moveInterval = MathUtils.random(MIN_MOVE_INTERVAL, MAX_MOVE_INTERVAL);
            movement.tryGridStep(combatant, Direction.values()[MathUtils.random(3)]);
        }
    }

    private void resetAttack() {
        intent = null;
        intentAge = 0;
        attackTimer = 0f;
        attackInterval = MathUtils.random(MIN_ATTACK_INTERVAL, MAX_ATTACK_INTERVAL);
    }

    /** Cooldown is checked here so a cooling skill is skipped in favour of a
     *  usable one, rather than chosen and then refused by the cast gate. */
    private EnemyIntent pickAction(BattleState battle, CombatSystem combat) {
        var caster = combatant.getCaster();
        for (Skill skill : caster.getDeck().all()) {
            var candidate = plan(battle, combat, skill);
            if (candidate != null) return candidate;
        }
        return plan(battle, combat, caster.getBasicAttack());
    }

    private EnemyIntent plan(BattleState battle, CombatSystem combat, Skill skill) {
        if (skill == null || combatant.getCaster().isOnCooldown(skill)) return null;
        int col = combatant.getCol(), row = combatant.getRow();
        int targetCol = battle.player.getCol(), targetRow = battle.player.getRow();
        SkillTargeting.Pattern pattern = skill.getShape() == Skill.Shape.STRIKE
            ? combat.planStrike(combatant, skill) : SkillTargeting.resolve(skill, col, row, FACING);
        boolean reaches = switch (pattern) {
            case SkillTargeting.StrikeGeometry strike -> strike.hits(targetCol, targetRow);
            case SkillTargeting.Self self -> true;
            case SkillTargeting.Zone zone -> targetRow == row && targetCol == zone.col();
            case SkillTargeting.Landing lob -> targetRow == row
                && targetCol - col == ((ProjectileConfig) skill.getShapeConfig()).getTargetRange() * FACING;
            case SkillTargeting.Beam beam -> targetRow == row && targetCol < col;
            case SkillTargeting.Lane lane -> targetRow == row && targetCol < col;
        };
        return reaches ? new EnemyIntent(skill, col, row, pattern) : null;
    }
}
