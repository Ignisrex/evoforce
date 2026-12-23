package com.silverignis.entities;

import com.silverignis.animation.AnimController;
import com.silverignis.animation.AnimSet;
import com.silverignis.registry.Monster;
import com.silverignis.components.*;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillDeck;
import com.silverignis.skills.slots.SkillSlots;
import com.silverignis.render.CharacterBillboard;
import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.status.visuals.StatusFx;

import java.util.List;

public class Enemy implements CharacterBillboard.Actor {

    private final AnimController  animController;
    private final Health          health;
    private final Stats           stats;
    private final StatusContainer statusContainer;
    private final StatusFx        statusFx;
    private final GridMovement    gridMovement;
    private final ActionController actions = new ActionController();

    /** Visual height above the ground plane (world units). Non-zero for jumps/floats. */
    public float visualHeight = 0f;
    @Override public float visualHeight() { return visualHeight; }

    private final Caster      caster   = new Caster(Team.ENEMY);

    private final Monster species;

    public Enemy(int col, int row, Monster species, AnimSet animSet, Stats stats) {
        this.species = species;
        this.stats  = stats;
        this.health = new Health(stats.getVitality());
        this.gridMovement = new GridMovement(
            new GridPosition(col, row),
            new GridBounds(Battlefield.COLS / 2, Battlefield.COLS - 1, 0, Battlefield.ROWS - 1));
        this.statusContainer = new StatusContainer(this);
        this.statusFx = new StatusFx(this);
        this.animController = new AnimController(animSet);
    }

    @Override public GridMovement   getGridMovement()   { return gridMovement; }
    @Override public AnimController getAnimController() { return animController; }
    @Override public ActionController getActionController() { return actions; }
    public GridPosition getGridPosition() { return gridMovement.getPosition(); }

    public int   getCol()       { return gridMovement.getPosition().getCol(); }
    public int   getRow()       { return gridMovement.getPosition().getRow(); }

    public void setupSkills(List<Skill> skills, Skill basicAttack) {
        for (Skill s : skills) caster.getDeck().add(s);
        caster.setBasicAttack(basicAttack);
    }

    public Caster     getCaster()      { return caster; }
    @Override public Monster getSpecies() { return species; }
    public Team       getTeam()        { return caster.getTeam(); }
    public SkillDeck  getDeck()        { return caster.getDeck(); }
    public SkillSlots getSlots()       { return caster.getSlots(); }
    public Skill      getBasicAttack() { return caster.getBasicAttack(); }

    // --- Entity-proper state ---

    public int     getHp()      { return health.getCurrent(); }
    public boolean isAlive()    { return health.getCurrent() > 0; }
    public boolean isDying()    { return health.getCurrent() <= 0 && !animController.isDeathComplete(); }
    public boolean isDead()     { return health.getCurrent() <= 0 && animController.isDeathComplete(); }

    public Health          getHealth()          { return health; }
    public Stats           getStats()           { return stats; }
    public StatusContainer getStatusContainer() { return statusContainer; }
    public StatusFx        statusFx()           { return statusFx; }

    /** Same shape as Player.update — deciding what this enemy does is EnemyAi's job. */
    public void update(float delta) {
        caster.update(delta);
        gridMovement.update(delta);
        animController.update(delta, actions.inHitstop());
    }
}
