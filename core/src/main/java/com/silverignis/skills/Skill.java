package com.silverignis.skills;

import com.badlogic.gdx.graphics.Texture;
import com.silverignis.animation.ActionPose;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.elements.Element;
import com.silverignis.skills.visuals.SkillVisuals;
import com.silverignis.skills.keywords.Keywords.Condition;
import com.silverignis.systems.combat.Combatant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;

/** Gameplay definition of a skill. Its look lives in a {@code SkillVisual}
 *  registered under the same id in {@link SkillVisuals}; nothing here names a
 *  texture, tint or effect beyond the menu icon. */
public final class Skill {

    public enum Shape{
        PROJECTILE,
        BEAM,
        STRIKE,
        AURA,
        ZONE
    }

    private final String id;
    private final String displayName;
    private final String description;
    private final Texture icon;

    //aspects of a skill
    private final Shape shape;
    private final Element element;
    private final List<Effect> effects;

    private final int cooldownTurns;

    private final ShapeConfig shapeConfig;

    private final float powerScale;
    private final float magicScale;
    private final int manaCost;
    private final int debt;
    private final Condition condition;
    private final FrameData frames;
    private final HitData hit;

    private final BiFunction<Skill, Combatant, SkillInstance> instanceFactory;


    private Skill(Builder b) {
        this.id = b.id;
        this.displayName = b.displayName;
        this.description = b.description;
        this.icon = b.icon;
        this.shape = b.shape;
        this.element = b.element;
        this.effects = Collections.unmodifiableList(new ArrayList<>(b.effects));
        this.cooldownTurns = b.cooldownTurns;
        this.shapeConfig = b.shapeConfig;
        this.powerScale = b.powerScale;
        this.magicScale = b.magicScale;
        this.manaCost = b.manaCost;
        this.debt = b.debt;
        this.condition = b.condition;
        this.frames = b.frames != null ? b.frames : FrameData.defaultFor(shape, isLob());
        HitData base = HitData.defaultFor(shape, isLob());
        this.hit = b.hit != null ? new HitData(b.hit[0], b.hit[1], base.freezesCaster()) : base;
        this.instanceFactory = b.instanceFactory;
    }

    public static Builder builder() { return new Builder(); }

    /** Optional cast bonus. The instance owns the actual effect. */
    public Condition getCondition() { return condition; }

    public String       getId()          { return id; }
    public String       getDisplayName() { return displayName; }
    public String       getDescription() { return description; }
    public Texture      getIcon()        { return icon; }
    public Shape        getShape()       { return shape; }
    public Element      getElement()     { return element; }
    public List<Effect> getEffects()     { return effects; }
    public int          getCooldownTurns() { return cooldownTurns; }
    public ShapeConfig  getShapeConfig() { return shapeConfig; }
    public float        getPowerScale() { return powerScale; }
    public float        getMagicScale() { return magicScale; }
    public int          getManaCost()   { return manaCost; }
    public int          getDebt()       { return debt; }
    public FrameData    getFrames()     { return frames; }
    public HitData      getHit()    { return hit; }
    public BiFunction<Skill, Combatant, SkillInstance> getInstanceFactory() { return this.instanceFactory; }

    public ActionPose getPose() {
        return switch (shape) {
            case BEAM, AURA, ZONE -> ActionPose.CAST;
            default -> ActionPose.ATTACK;
        };
    }

    public boolean isLob() {
        return shapeConfig instanceof ProjectileConfig p && p.getMovementType() == ProjectileConfig.MovementType.LOB;
    }

    public static final class Builder {
        private String id;
        private String displayName;
        private String description;
        private Texture icon;
        private Shape shape;
        private Element element;
        private final List<Effect> effects = new ArrayList<>();
        private int cooldownTurns = -1;
        private ShapeConfig shapeConfig;
        private float powerScale = 0f;
        private float magicScale = 0f;
        private int manaCost = 1;
        private int debt = 0;
        private Condition condition;
        private FrameData frames;
        private int[] hit;
        private BiFunction<Skill, Combatant, SkillInstance> instanceFactory;

        private Builder() {}

        public Builder id(String v)                                 { this.id = v; return this; }
        public Builder displayName(String v)                        { this.displayName = v; return this; }
        public Builder description(String v)                        { this.description = v; return this; }
        public Builder icon(Texture v)                              { this.icon = v; return this; }
        public Builder shape(Shape v)                               { this.shape = v; return this; }
        public Builder element(Element v)                           { this.element = v; return this; }
        public Builder cooldownTurns(int turns) {
            if (turns < 0) throw new IllegalArgumentException("Cooldown turns must be nonnegative");
            cooldownTurns = turns;
            return this;
        }
        public Builder shapeConfig(ShapeConfig v)                   { this.shapeConfig = v; return this; }
        public Builder powerScale(float v)                          { this.powerScale = v; return this; }
        public Builder magicScale(float v)                          { this.magicScale = v; return this; }
        public Builder manaCost(int v)                              { this.manaCost = v; return this; }
        public Builder condition(Condition v) { this.condition = v; return this; }
        public Builder debt(int v)                                  { this.debt = v; return this; }
        public Builder frames(int startup, int active, int recovery) { this.frames = new FrameData(startup, active, recovery); return this;}
        public Builder hit(int hitstun, int hitstop) { this.hit = new int[] {hitstun, hitstop}; return this; }
        public Builder instance(BiFunction<Skill, Combatant, SkillInstance> v) {this.instanceFactory = v; return  this; }

        public Builder effect(Effect e)                             { this.effects.add(e); return this; }
        public Builder effects(List<Effect> e) {
            this.effects.clear();
            if (e != null) this.effects.addAll(e);
            return this;
        }

        public Skill build() {
            require(id,          "id");
            // Fails at load, not on first cast: every skill must have a look.
            if (!SkillVisuals.has(id)) throw new IllegalStateException(
                "Skill '" + id + "' has no visual registered in SkillVisuals");
            require(displayName, "displayName");
            require(description, "description");
            require(icon,        "icon");
            require(shape,       "shape");
            require(element,     "element");
            if (cooldownTurns < 0) throw missing("cooldownTurns");
            return new Skill(this);
        }

        private void require(Object v, String field) {
            if (v == null) throw missing(field);
        }

        private IllegalStateException missing(String field) {
            String which = id != null ? id : "<unknown>";
            return new IllegalStateException(
                "Skill '" + which + "' missing required field '" + field + "'");
        }
    }
}
