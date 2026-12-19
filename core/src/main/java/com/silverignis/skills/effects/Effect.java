package com.silverignis.skills.effects;

import com.silverignis.systems.combat.Status;
import com.silverignis.systems.combat.StatusFactory;
import com.silverignis.systems.combat.StatusType;

import java.util.function.Supplier;

public final class Effect {

    private final EffectType type;

    private final int value;
    private final float duration;
    private final int chance;
    private final int hpPerTick;
    private final StatusType statusType;

    private final Supplier<Status> factory;

    private Effect(EffectType type, int value, float duration, int chance, StatusType statusType,
                   Supplier<Status> factory) {
        this(type, value, duration, chance, statusType, factory, 0);
    }

    private Effect(EffectType type, int value, float duration, int chance, StatusType statusType,
                   Supplier<Status> factory, int hpPerTick) {
        this.hpPerTick = hpPerTick;
        this.type = type;
        this.value = value;
        this.duration = duration;
        this.chance = chance;
        this.statusType = statusType;
        this.factory = factory;
    }

    public static Effect damage(int amount) {
        return new Effect(EffectType.DAMAGE, amount, 0f, 100, null, null);
    }

    public static Effect heal(int amount) {
        return new Effect(EffectType.HEAL, amount, 0f, 100, null, null);
    }

    public static Effect knockback(int tiles) {
        return new Effect(EffectType.KNOCKBACK, tiles, 0f, 100, null, null);
    }

    public static Effect timed(StatusType type, float seconds) {
        return new Effect(EffectType.APPLY_STATUS, 0, seconds, 100, type, StatusFactory.timed(type, seconds));
    }

    public static Effect stacks(StatusType type, int stacks) {
        return new Effect(EffectType.APPLY_STATUS, stacks, 0, 100, type, StatusFactory.stacks(type, stacks));
    }

    public static Effect turns(StatusType type, int turns) {
        return new Effect(EffectType.APPLY_STATUS, turns, 0, 100, type, StatusFactory.turns(type, turns));
    }

    public static Effect apply(StatusType type) {
        return new Effect(EffectType.APPLY_STATUS, 0, 0, 100, type, StatusFactory.persistent(type));
    }

    public static Effect regen(int stacks, int hpPerTick) {
        return new Effect(EffectType.APPLY_STATUS, stacks, 0, 100, StatusType.REGEN,
            StatusFactory.regen(stacks, hpPerTick), hpPerTick);
    }

    public Effect chance(int percent) {
        if (factory == null) throw new IllegalStateException("Only status effects support chance");
        if (percent < 0 || percent > 100) throw new IllegalArgumentException("Chance must be 0..100");
        return new Effect(type, value, duration, percent, statusType, factory, hpPerTick);
    }

    public Status createStatus() {
        if (factory == null) throw new IllegalStateException("Expected a status effect");
        return factory.get();
    }

    public EffectType getType() {
        return type;
    }

    public int getValue() {
        return value;
    }

    public int getHpPerTick() { return hpPerTick; }

    public float getDuration() {
        return duration;
    }

    public int getChance() {
        return chance;
    }

    public StatusType getStatusType() { return statusType; }

}
