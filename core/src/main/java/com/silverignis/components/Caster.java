package com.silverignis.components;

import com.silverignis.skills.EnemyCooldowns;
import com.silverignis.skills.PlayerCooldowns;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillCooldowns;
import com.silverignis.skills.SkillDeck;
import com.silverignis.skills.slots.SkillSlots;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.traits.TraitsContainer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Role component for entities that can stage and cast skills. Owns:
 * <ul>
 *   <li>{@link SkillDeck} — skills the caster has access to;</li>
 *   <li>{@link SkillSlots} — the X/Y/B staged loadout;</li>
 *   <li>a swappable {@code basicAttack} {@link Skill} — fired by the dedicated
 *       {@code ATTACK_BASIC} button;</li>
 *   <li>the caster's {@link Team} — read by team-aware skill instances (notably
 *       {@code ProjectileInstance}) to flip direction and pick the opposing target;</li>
 * </ul>
 *
 * <p>Composed onto an entity (rather than inherited from). The entity's own
 * {@code update} must call {@link #update(float)} so basic attack timer ticks.
 */
public class Caster {

    private final Team       team;
    private final SkillDeck  deck      = new SkillDeck();
    private final SkillSlots slots     = new SkillSlots();

    private final SkillCooldowns cooldowns;
    private Skill basicAttack;

    /* Universal real-time basic attack rate; deck cooldowns count turns instead. */
    public static final float BASIC_ATTACK_COOLDOWN = 0.75f;
    // Use double precision to avoid adding a tick through accumulated float error.
    private double basicAttackRemaining;

    public record LoadedSkill(Skill skill, SlotKey from) { }

    private final List<LoadedSkill> loadedSkills = new ArrayList<>();

    private final TraitsContainer traits = new TraitsContainer();

    public Caster(Team team) {
        this.team = team;
        cooldowns = switch (team) {
            case PLAYER -> new PlayerCooldowns();
            case ENEMY -> new EnemyCooldowns();
        };
    }

    public Team       getTeam()             { return team; }
    public SkillDeck  getDeck()             { return deck; }
    public SkillSlots getSlots()            { return slots; }
    public Skill      getBasicAttack()      { return basicAttack; }
    public void       setBasicAttack(Skill s) { this.basicAttack = s; }

    public TraitsContainer getTraits() { return this.traits; }

    public void update(float delta) {
        update(delta, 1f);
    }

    /** Recovery modifiers affect deck skills only. Basic attacks always use ordinary combat time. */
    public void update(float delta, float recoveryFactor) {
        basicAttackRemaining = Math.max(0f, basicAttackRemaining - delta);
        cooldowns.elapse((double) delta * recoveryFactor);
    }

    public void onTurnStart(int turn) {
        cooldowns.onTurnStart(turn);
    }

    public List<Skill> drawHand(int size, SkillSlots draft) {
        return deck.drawHand(size, draft, skill -> isOnCooldown(skill) || isLoaded(skill));
    }

    public void startCooldown(Skill skill) {
        if (skill == basicAttack) basicAttackRemaining = BASIC_ATTACK_COOLDOWN;
        else cooldowns.start(skill);
    }

    public boolean isOnCooldown(Skill skill) {
        return skill == basicAttack ? basicAttackRemaining > 0f : cooldowns.isOnCooldown(skill);
    }

    public float basicAttackRemaining() { return (float) basicAttackRemaining; }

    public void loadSkill(Skill skill, SlotKey from) {
        this.loadedSkills.add(new LoadedSkill(skill, from));
    }

    public boolean areSkillsLoaded(){
        return !this.loadedSkills.isEmpty();
    }

    /** Read-only, in load (= fire) order. */
    public List<LoadedSkill> loadedView() {
        return Collections.unmodifiableList(loadedSkills);
    }

    public boolean isLoaded(Skill skill) {
        for (LoadedSkill entry : loadedSkills) if (entry.skill() == skill) return true;
        return false;
    }

    public int loadedCount() { return loadedSkills.size(); }

    public List<LoadedSkill> releaseLoadedSkills() {
        List<LoadedSkill> drained = new ArrayList<>(this.loadedSkills);
        this.loadedSkills.clear();
        return drained;
    }

    public void resetStaging() {
        this.slots.clearAll();
        this.loadedSkills.clear();
    }

    public void clearCooldowns(){
        cooldowns.clear();
        basicAttackRemaining = 0f;
    }
}
