package com.silverignis.skills;

/** Maximum forward movement and the independent number of tiles struck beyond it. */
public record StrikeConfig(int dashTiles, int hitTiles, int cultivatedDashTiles) implements ShapeConfig {
    public StrikeConfig(int dashTiles, int hitTiles) {
        this(dashTiles, hitTiles, dashTiles);
    }

    public StrikeConfig {
        if (dashTiles < 0 || cultivatedDashTiles < 0 || hitTiles < 1)
            throw new IllegalArgumentException("A strike requires nonnegative dash limits and at least one hit tile");
    }

    public StrikeConfig whenCultivated(int tiles) {
        return new StrikeConfig(dashTiles, hitTiles, tiles);
    }

    public int maxDash(boolean cultivated) {
        return cultivated ? cultivatedDashTiles : dashTiles;
    }
}
