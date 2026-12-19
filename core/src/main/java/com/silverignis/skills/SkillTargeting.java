package com.silverignis.skills;

import com.silverignis.entities.Battlefield;

/**
 * Cast geometry in panel coordinates. Occupancy, collisions and timing stay in combat.
 * A pattern describes potential reach from the given origin, never confirmed hits.
 */
public final class SkillTargeting {
    private SkillTargeting() {}

    public sealed interface Pattern {}
    public record Beam(int firstCol, int lastCol, int row) implements Pattern {}
    public record Lane(int firstCol, int lastCol, int firstRow, int rowSpan) implements Pattern {}
    public record StrikeGeometry(int dashCol, int firstHitCol, int hitTiles, int row) implements Pattern {}
    public record Landing(int col, int row) implements Pattern {}
    public record Zone(int col, int row, boolean pull) implements Pattern {}
    public record Self(int col, int row) implements Pattern {}

    public static Pattern resolve(Skill skill, int col, int row, int dir) {
        return resolve(skill.getShape(), skill.getShapeConfig(), col, row, dir);
    }

    static Pattern resolve(Skill.Shape shape, ShapeConfig config, int col, int row, int dir) {
        if (dir != 1 && dir != -1) throw new IllegalArgumentException("Facing must be +1 or -1");
        return switch (shape) {
            case BEAM -> beam(col, row, dir);
            case PROJECTILE -> {
                ProjectileConfig shot = projectile(config);
                yield shot.getMovementType() == ProjectileConfig.MovementType.LOB
                    ? landing(shot, col, row, dir) : lane(shot, col, row, dir);
            }
            case STRIKE -> strike(config, col, row, dir);
            case ZONE -> new Zone(zoneColumn(col, dir), row, config instanceof ZoneConfig z && z.pull);
            case AURA -> new Self(col, row);
        };
    }

    public static ProjectileConfig projectile(ShapeConfig config) {
        return config instanceof ProjectileConfig shot ? shot : ProjectileConfig.straight(10f);
    }

    private static int farEdge(int dir) { return dir > 0 ? Battlefield.COLS - 1 : 0; }

    public static Beam beam(int col, int row, int dir) {
        return new Beam(col + dir, farEdge(dir), row);
    }

    public static Lane lane(ProjectileConfig shot, int col, int row, int dir) {
        int span = shot.getRowSpan();
        return new Lane(col + dir, farEdge(dir), Math.min(row, Battlefield.ROWS - span), span);
    }

    public static Landing landing(ProjectileConfig shot, int col, int row, int dir) {
        return new Landing(Math.clamp(col + dir * shot.getTargetRange(), 0, Battlefield.COLS - 1), row);
    }

    public static StrikeGeometry strike(ShapeConfig config, int col, int row, int dir) {
        StrikeConfig strike = config instanceof StrikeConfig s ? s : new StrikeConfig(1, 1);
        int dashCol = col + dir * strike.getDashTiles();
        return new StrikeGeometry(dashCol, dashCol + dir, strike.getHitTiles(), row);
    }

    public static int zoneColumn(int col, int dir) { return col + dir; }
}
