package com.silverignis.skills;

/**
 * Shape-specific configuration for {@code ZONE} skills.
 *
 * <p>Controls how long the zone stays active, how often it ticks, and whether
 * it pulls aligned opposing combatants inward (Void Pull) instead of only
 * affecting the single combatant standing on the zone tile.
 */
public final class ZoneConfig implements ShapeConfig {

    public enum Activation { PERIODIC, ON_CONTACT }

    public final Activation activation;

    /** When true, each tick drags aligned foes one tile toward the zone tile. */
    public final boolean pull;
    /** Active-phase length in seconds. */
    public final float duration;
    /** Seconds between periodic effect ticks. Unused for contact traps. */
    public final float tickInterval;

    public ZoneConfig(boolean pull, float duration, float tickInterval) {
        this(Activation.PERIODIC, pull, duration, tickInterval);
    }

    public static ZoneConfig trap(float duration) {
        return new ZoneConfig(Activation.ON_CONTACT, false, duration, 0f);
    }

    private ZoneConfig(Activation activation, boolean pull, float duration, float tickInterval) {
        this.activation = activation;
        this.pull = pull;
        this.duration = duration;
        this.tickInterval = tickInterval;
    }
}
