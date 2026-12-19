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
            case BURN -> () -> new BurnStatus(seconds);
            case SHIELD -> () -> new ShieldStatus(seconds);
            case POWER_UP -> () -> new PowerUpStatus(seconds);
            case MAGIC_UP -> () -> new MagicUpStatus(seconds);
            case FROSTBITE -> () -> new FrostbiteStatus(seconds);
            case VENOM -> () -> new VenomStatus(seconds);
            case CONDUCTIVE -> () -> new ConductiveStatus(seconds);
            case GRAVITY -> () -> new GravityStatus(seconds);
            case MIASMA -> () -> new MiasmaStatus(seconds);
            default -> throw new IllegalArgumentException("Unsupported timed status: " + type);
        };
    }

    public static Supplier<Status> stacks(StatusType type, int count) {
        if (count <= 0) throw new IllegalArgumentException("Expected positive stacks");
        return switch (type) {
            case FREEZE -> () -> new FreezeStatus(count);
            case POISON -> () -> new PoisonStatus(count);
            case COMBUSTION -> () -> new CombustionStatus(count);
            case CHILL -> () -> new ChillStatus(count);
            default -> throw new IllegalArgumentException("Unsupported stack application: " + type);
        };
    }

    public static Supplier<Status> turns(StatusType type, int count) {
        if (count <= 0) throw new IllegalArgumentException("Expected positive turn count");
        return switch (type) {
            case POWER_UP, MAGIC_UP -> () -> new TurnStatus(type, count);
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

    public static Supplier<Status> regen(float seconds, int healing) {
        checkDuration(seconds);
        if (healing <= 0) throw new IllegalArgumentException("Expected positive healing");
        return () -> new RegenStatus(seconds, healing);
    }

    private static void checkDuration(float seconds) {
        if (!Float.isFinite(seconds) || seconds <= 0)
            throw new IllegalArgumentException("Expected a positive finite duration");
    }
}
