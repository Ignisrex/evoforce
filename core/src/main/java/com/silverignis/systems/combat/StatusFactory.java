package com.silverignis.systems.combat;

import com.silverignis.systems.combat.status.*;

import java.util.function.Supplier;

/** Validate the authored application once. Each landed effect creates its own status. */
public final class StatusFactory {
    private StatusFactory() {}

    public static Supplier<Status> timed(StatusType type, float seconds) {
        checkDuration(seconds);
        return switch (type) {
            case STUN -> () -> new StunStatus(seconds);
            default -> throw new IllegalArgumentException("Unsupported timed status: " + type);
        };
    }

    public static Supplier<Status> stacks(StatusType type, int count) {
        if (count <= 0) throw new IllegalArgumentException("Expected positive stacks");
        return switch (type) {
            case FREEZE -> () -> new FreezeStatus(count);
            case VENOM -> () -> new VenomStatus(count);
            case FROSTBITE -> () -> new FrostbiteStatus(count);
            case BURN -> () -> new BurnStatus(count);
            case POISON -> () -> new PoisonStatus(count);
            case COMBUSTION -> () -> new CombustionStatus(count);
            case CHILL -> () -> new ChillStatus(count);
            default -> throw new IllegalArgumentException("Unsupported stack application: " + type);
        };
    }

    public static Supplier<Status> turns(StatusType type, int count) {
        if (count <= 0) throw new IllegalArgumentException("Expected positive turn count");
        return switch (type) {
            case POWER_UP -> () -> new PowerUpStatus(count);
            case MAGIC_UP -> () -> new MagicUpStatus(count);
            case MIASMA -> () -> new MiasmaStatus(count);
            default -> throw new IllegalArgumentException("Unsupported turn status: " + type);
        };
    }

    public static Supplier<Status> persistent(StatusType type) {
        return switch (type) {
            case SHIELD -> ShieldStatus::new;
            case GRAVITY -> GravityStatus::new;
            case CONDUCTIVE -> ConductiveStatus::new;
            default -> throw new IllegalArgumentException("Unsupported persistent status: " + type);
        };
    }

    public static Supplier<Status> regen(int stacks, int healing) {
        if (stacks <= 0) throw new IllegalArgumentException("Expected positive stacks");
        if (healing <= 0) throw new IllegalArgumentException("Expected positive healing");
        return () -> new RegenStatus(stacks, healing);
    }

    private static void checkDuration(float seconds) {
        if (!Float.isFinite(seconds) || seconds <= 0)
            throw new IllegalArgumentException("Expected a positive finite duration");
    }
}
