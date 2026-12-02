package com.silverignis.skills;

public record HitData(int hitstun, int hitstop, boolean freezesCaster) {
    public HitData {
        if (hitstun < 0 || hitstop < 0) throw new IllegalArgumentException("negative hit data");
    }

    static HitData defaultFor(Skill.Shape shape, boolean lob) {
        if (lob) return new HitData(27, 4, false);
        return switch (shape) {
            case STRIKE -> new HitData(32, 10, true);
            case PROJECTILE -> new HitData(16, 3, false);
            case BEAM -> new HitData(27, 3, false);
            case AURA, ZONE -> new HitData(0, 0, false);
        };
    }
}
